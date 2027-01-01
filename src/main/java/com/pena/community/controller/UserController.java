
package com.pena.community.controller;

import com.pena.community.entity.User;
import com.pena.community.repository.UserRepository;
import com.pena.community.service.UserService;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpSession;

@Controller
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public UserController(
            UserService userService,
            UserRepository userRepository, BCryptPasswordEncoder encoder) {

        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = encoder;
    }

    // Home page
    @GetMapping("/")
    public String home() {
        return "index";
    }

    // Register page
    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    // Register user
    @PostMapping("/register")
    public String registerUser(
            @ModelAttribute User user,
            Model model) {

        if (user.getFullName() == null || user.getFullName().isBlank()
                || user.getFullName().length() > 100 || user.getEmail() == null
                || user.getEmail().length() > 254 || !user.getEmail().matches("[^@\\s]+@[^@\\s]+[.][^@\\s]+")
                || user.getPassword() == null || user.getPassword().length() < 8
                || user.getPassword().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("error", "invalid");
            return "register";
        }
        user.setEmail(user.getEmail().toLowerCase(java.util.Locale.ROOT));
        if (userRepository.existsByEmailIgnoreCase(user.getEmail())) {
            model.addAttribute("error", "duplicate");
            return "register";
        }

        user.setPassword(
                passwordEncoder.encode(user.getPassword())
        );

        user.setRole("ROLE_USER");

        try {
            userService.saveUser(user);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            model.addAttribute("error", "duplicate");
            return "register";
        }

        return "redirect:/login";
    }

    // Login page
    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping({"/dashboard", "/profile"})
    public String dashboard(java.security.Principal principal, Model model,
                            jakarta.servlet.http.HttpServletRequest request) {
        model.addAttribute("user", userRepository.findByEmailIgnoreCase(principal.getName()).orElseThrow());
        return request.getRequestURI().equals("/profile") ? "profile" : "dashboard";
    }
}
