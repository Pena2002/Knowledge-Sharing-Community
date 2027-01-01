package com.pena.community.controller;

import com.pena.community.service.MediaService;
import com.pena.community.service.LocalBackup;
import jakarta.servlet.http.HttpSession;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.util.Map;
import java.security.Principal;
import static com.pena.community.controller.KnowledgeController.*;

@ControllerAdvice
class Viewer {
    private final JdbcTemplate db;
    Viewer(JdbcTemplate db) {this.db=db;}

    @ModelAttribute("demoMode")
    boolean demoMode(@org.springframework.beans.factory.annotation.Value("${spring.datasource.url}") String url) {
        return url.startsWith("jdbc:h2:file:./data/exam-demo-zh;");
    }

    @ModelAttribute(value="me",binding=false)
    Map<String,Object> viewer(Principal user, HttpSession session) {
        if(user==null) return Map.of("id",0L,"role","GUEST","unread",0);
        var viewer=db.queryForMap("""
            select id,full_name,email,bio,role,blocked,
            (select count(*) from letters where recipient=u.id and seen=false) as mail,
            (select id from media where user_id=u.id) as avatar,
            (select count(*) from notices where recipient=u.id and seen=false) as unread
            from users u where email=?
            """,user.getName());
        if(Boolean.TRUE.equals(viewer.get("blocked"))) {
            session.invalidate();
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        return viewer;
    }
}

@Controller
public class AccountController {
    private final JdbcTemplate db;
    private final MediaService media;
    private final BCryptPasswordEncoder encoder;
    private final LocalBackup backup;

    public AccountController(JdbcTemplate db,MediaService media,BCryptPasswordEncoder encoder,LocalBackup backup) {
        this.db=db;
        this.media=media;
        this.encoder=encoder;
        this.backup=backup;
    }

    @GetMapping("/profile")
    String profile() {return "profile";}

    @PostMapping("/profile")
    @Transactional
    String update(@RequestParam String fullName,@RequestParam(defaultValue="") String bio,
                  @RequestParam(required=false) MultipartFile avatar,@RequestParam(defaultValue="false") boolean remove,
                  @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        if(fullName.isBlank()||fullName.length()>100||bio.length()>500) return "redirect:/profile?invalid";
        db.update("update users set full_name=?,bio=? where id=?",fullName.strip(),bio.strip(),id(me));
        db.update("update knowledge_articles set author=? where author_id=?",fullName.strip(),id(me));
        media.store(id(me),"avatar",avatar,remove);
        return "redirect:/profile?done";
    }

    @PostMapping("/password")
    String password(@RequestParam String current,@RequestParam String replacement,HttpSession session,
                    @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        String hash=db.queryForObject("select password from users where id=?",String.class,id(me));
        if(!encoder.matches(current,hash)||replacement.length()<8||replacement.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
            return "redirect:/profile?invalid";
        check(db.update("update users set password=? where id=? and password=?",encoder.encode(replacement),id(me),hash)==1);
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/notices")
    String notices(Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        m.addAttribute("items",db.queryForList("""
            select n.*,u.full_name,a.title from notices n join users u on n.actor=u.id
            left join knowledge_articles a on a.id=n.article_id where recipient=? and (a.stage='live' or n.article_id is null) order by n.id desc
            """,id(me)));
        db.update("update notices set seen=true where recipient=?",id(me));
        return "notices";
    }

    @GetMapping({"/dashboard","/admin"})
    String dashboard(Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me,
                     jakarta.servlet.http.HttpServletRequest request) {
        boolean all=request.getRequestURI().equals("/admin");
        check(!all||admin(me));
        String where=all?" where stage='live'":" where stage='live' and author_id=?";
        Object[] args=all?new Object[0]:new Object[]{id(me)};
        m.addAttribute("all",all);
        m.addAttribute("points", db.queryForObject("select points from learning_scores where id=?",Long.class,id(me)));
        m.addAttribute("passed",db.queryForObject("select count(distinct quiz_id) from attempts where user_id=? and score*100>=total*70",Integer.class,id(me)));
        m.addAttribute("quizCount",db.queryForObject("select count(*) from quizzes",Integer.class));
        m.addAttribute("stats",db.queryForMap("select count(*) as total,coalesce(sum(hits),0) as views from knowledge_articles"+where,args));
        m.addAttribute("followers",db.queryForObject(all?"select count(*) from users":"select count(*) from follows where writer=?",Integer.class,args));
        m.addAttribute("chart",db.queryForList("select category,count(*) as amount,sum(hits) as hits from knowledge_articles"+where+" group by category order by amount desc",args));
        if(all) {
            m.addAttribute("members",db.queryForList("select id,full_name,email,role,blocked from users order by id"));
            m.addAttribute("queue",db.queryForList("""
                select a.id,a.title,a.stage,a.featured,a.author,
                (select count(*) from reports where article_id=a.id) as flags
                from knowledge_articles a where stage<>'draft'
                order by flags desc, case when stage='pending' then 0 else 1 end,a.id desc
                """));
            m.addAttribute("review",db.queryForObject("select count(*) from settings where setting_key='review' and enabled",Integer.class)>0);
            m.addAttribute("custom",db.queryForList("select label from topics order by label",String.class));
        }
        return "dashboard";
    }

    @PostMapping("/admin/backup")
    String backup(@ModelAttribute(value="me",binding=false) Map<String,Object> me) throws java.io.IOException {
        check(admin(me));
        backup.backup();
        return "redirect:/admin?done";
    }
}
