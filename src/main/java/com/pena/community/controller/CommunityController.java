package com.pena.community.controller;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import static com.pena.community.controller.KnowledgeController.*;

@Controller
public class CommunityController {
    private final JdbcTemplate db;
    CommunityController(JdbcTemplate db) {this.db=db;}

    private static final String PEOPLE="""
        select u.id,u.full_name,u.bio,
            (select id from media where user_id=u.id) as avatar,
            (select count(*) from follows where writer=u.id) as followers,
            (select count(*) from knowledge_articles where author_id=u.id and stage='live') as total,
            (select count(*) from feedback f join knowledge_articles a on a.id=f.article_id
                where a.stage='live' and a.author_id=u.id and f.vote=1) as likes
        from users u where not u.blocked
        """;

    private Map<String,Object> person(long uid) {
        return db.queryForList(PEOPLE+" and u.id=?",uid).stream().findFirst()
            .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping("/people")
    String people(@RequestParam(defaultValue="") String q,Model m) {
        m.addAttribute("people",db.queryForList(PEOPLE+" and locate(lower(?),lower(full_name))>0 order by total desc,likes desc,u.id",q.trim()));
        m.addAttribute("q",q);
        return "people";
    }

    @GetMapping("/people/{uid}")
    String profile(@PathVariable long uid,Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        m.addAttribute("person",person(uid));
        m.addAttribute("subscribed",db.queryForObject("select count(*) from follows where writer=? and fan=?",Integer.class,uid,id(me))>0);
        m.addAttribute("posts",db.queryForList("select id,title,hits,tags from "+KnowledgeController.localizedArticles()+" posts where stage='live' and author_id=? order by id desc",uid));
        return "person";
    }

    @PostMapping("/subscribe/{uid}")
    @Transactional
    String subscribe(@PathVariable long uid,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(id(me)!=uid);
        person(uid);
        if(db.update("delete from follows where writer=? and fan=?",uid,id(me))==0) {
            db.update("insert into follows(writer,fan) values(?,?)",uid,id(me));
            db.update("insert into notices(recipient,actor,event_type) values(?,?,'followed')",uid,id(me));
        }
        return "redirect:/people/"+uid;
    }

    @GetMapping({"/messages","/messages/{uid}"})
    String inbox(@PathVariable(required=false) Long uid,Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        long self=id(me);
        if(uid!=null) {
            check(self!=uid);
            m.addAttribute("peer",person(uid));
            m.addAttribute("letters",conversation(self,uid,0));
        }
        m.addAttribute("contacts",db.queryForList("""
            select u.id,u.full_name,(select id from media where user_id=u.id) as avatar,
            (select count(*) from letters where sender=u.id and recipient=? and not seen) as unread,
            (select max(id) from letters where (sender=u.id and recipient=?) or (recipient=u.id and sender=?)) as latest
            from users u where u.id<>? and not blocked order by latest desc nulls last,u.full_name
            """,self,self,self,self));
        return "messages";
    }

    private List<Map<String,Object>> conversation(long self,long peer,long after) {
        var rows=db.queryForList("""
            select id,sender,body,formatdatetime(sent,'dd.MM HH:mm') as stamp from letters
            where id>? and ((sender=? and recipient=?) or (sender=? and recipient=?)) order by id
            """,after,self,peer,peer,self);
        if(!rows.isEmpty()) db.update("update letters set seen=true where sender=? and recipient=? and id<=? and not seen",
                peer,self,id(rows.get(rows.size()-1)));
        return rows;
    }

    @GetMapping("/messages/{uid}/updates")
    @ResponseBody
    List<Map<String,Object>> updates(@PathVariable long uid,@RequestParam long after,
            @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(id(me)!=uid);
        person(uid);
        return conversation(id(me),uid,after);
    }

    @PostMapping("/messages/{uid}")
    String send(@PathVariable long uid,@RequestParam String body,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(id(me)!=uid);
        person(uid);
        if(body.isBlank()||body.length()>3000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        db.update("insert into letters(sender,recipient,body) values(?,?,?)",id(me),uid,body.strip());
        return "redirect:/messages/"+uid;
    }

    @PostMapping("/admin/member/{uid}")
    String block(@PathVariable long uid,@RequestParam boolean blocked,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(admin(me)&&id(me)!=uid);
        check(db.update("update users set blocked=? where id=? and role='ROLE_USER'",blocked,uid)==1);
        return "redirect:/admin#members";
    }

    @PostMapping("/admin/review")
    String review(@RequestParam boolean enabled,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(admin(me));
        db.update("merge into settings(setting_key,enabled) key(setting_key) values('review',?)",enabled);
        return "redirect:/admin#moderation";
    }

    @PostMapping("/admin/topic")
    @Transactional
    String topic(@RequestParam String label,@RequestParam(defaultValue="false") boolean remove,
            @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(admin(me));
        String topic=label.strip();
        if(topic.isBlank()||topic.length()>60) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if(remove) {
            if(db.update("delete from topics where label=?",topic)==1)
                db.update("update knowledge_articles set category='Other' where category=?",topic);
        } else if(!Set.of("Education","Technology","Science","World Knowledge","Other").contains(topic)) {
            db.update("merge into topics(label) key(label) values(?)",topic);
        }
        return "redirect:/admin#categories";
    }

    @PostMapping("/admin/article/{key}")
    @Transactional
    String moderate(@PathVariable long key,@RequestParam String action,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(admin(me));
        var post=db.queryForList("select stage,author_id from knowledge_articles where id=? and stage<>'draft' for update",key)
                .stream().findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
        boolean live="live".equals(post.get("stage"));
        switch(action) {
            case "feature" -> {
                check(live);
                db.update("update knowledge_articles set featured=not featured where id=?",key);
            }
            case "approve","reject" -> {
                boolean publish=action.equals("approve");
                db.update("update knowledge_articles set stage=?,featured=false where id=?",publish?"live":"rejected",key);
                if(!live && publish) notifyFollowers(db,key,((Number)post.get("author_id")).longValue());
            }
            case "resolve" -> db.update("delete from reports where article_id=?",key);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        return "redirect:/admin#moderation";
    }
}
