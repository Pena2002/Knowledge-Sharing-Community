package com.pena.community.controller;

import com.pena.community.entity.Knowledge;
import com.pena.community.repository.KnowledgeRepository;

import java.security.Principal;
import com.pena.community.repository.UserRepository;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/knowledge")
public class KnowledgeController {

    private final KnowledgeRepository repository;

    private final UserRepository users;

    public KnowledgeController(
            KnowledgeRepository repository, UserRepository users) {
        this.users = users;
        this.repository = repository;
    }

    @GetMapping("/new")
    public String newArticle() {
        return "create-article";
    }

    @PostMapping("/save")
    public String saveArticle(
            @RequestParam String title,
            @RequestParam String content,
            @RequestParam String category,
            Principal principal,
            Model model) {

        var account = users.findByEmailIgnoreCase(principal.getName()).orElseThrow();

        if (title.isBlank() || title.length() > 200
                || content.isBlank()
                || content.length() > 20000
                || !java.util.Set.of(
                "Education", "Technology",
                "Science", "World Knowledge", "Other"
        ).contains(category)) {

            model.addAttribute("error",
                    "badArticle");
            return "redirect:/knowledge/new?invalid";
        }

        Knowledge knowledge = new Knowledge();

        knowledge.setTitle(title.trim());
        knowledge.setContent(content.trim());
        knowledge.setCategory(category);

        knowledge.setAuthor(account.getFullName());
        knowledge.setAuthorId(account.getId());
        repository.save(knowledge);

        return "redirect:/knowledge";
    }

    @GetMapping
    public String allArticles(
            @RequestParam(defaultValue = "") String q,
            @RequestParam(defaultValue = "") String category,
            Model model) {

        model.addAttribute("query", q);
        model.addAttribute("selectedCategory", category);
        if (!category.isBlank()) {
            model.addAttribute("articles", repository.findByCategoryOrderByCreatedAtDesc(category));
        } else if (q.isBlank()) {
            model.addAttribute("articles",
                    repository.findAllByOrderByCreatedAtDesc());
        } else {
            model.addAttribute("articles",
                    repository
                            .findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(q));
        }

        model.addAttribute("pageTitle", "explore");

        return "articles";
    }

    @GetMapping("/my")
    public String myArticles(
            Principal principal,
            Model model) {

        var account = users.findByEmailIgnoreCase(principal.getName()).orElseThrow();

        model.addAttribute("articles",
                repository.findByAuthorIdOrderByCreatedAtDesc(
                        account.getId()));

        model.addAttribute("pageTitle", "mine");

        return "articles";
    }
}