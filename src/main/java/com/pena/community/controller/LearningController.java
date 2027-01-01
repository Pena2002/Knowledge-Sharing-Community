package com.pena.community.controller;

import com.pena.community.service.Certificate;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.MessageSource;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import static com.pena.community.controller.KnowledgeController.*;

@Controller
public class LearningController {
    private final JdbcTemplate db;
    private final MessageSource messages;
    private final Map<Long,Long> active=new ConcurrentHashMap<>();

    public LearningController(JdbcTemplate db,MessageSource messages) {
        this.db=db;
        this.messages=messages;
    }

    private long insert(String sql,Object... params) {
        var holder=new GeneratedKeyHolder();
        db.update(c->{
            var st=c.prepareStatement(sql,new String[]{"id"});
            for(int i=0;i<params.length;i++) st.setObject(i+1,params[i]);
            return st;
        },holder);
        return holder.getKey().longValue();
    }

    private Map<String,Object> one(String sql,Object... params) {
        return db.queryForList(sql,params).stream().findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static void require(boolean valid) {
        if(!valid) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    }

    @GetMapping("/api/search")
    @ResponseBody
    List<Map<String,Object>> search(@RequestParam(defaultValue="") String q) {
        if(q.isBlank() || q.length()>180) return List.of();
        return db.queryForList("""
            select id as "id",title as "title",author as "author" from %s articles
            where stage='live' and locate(lower(?),lower(concat(title,' ',author,' ',tags,' ',content)))>0
            order by featured desc,hits desc,id desc limit 6
            """.formatted(localizedArticles()),q.strip());
    }

    @GetMapping("/api/online")
    @ResponseBody
    List<Map<String,Object>> online(@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        long now=System.currentTimeMillis();
        active.put(id(me),now);
        active.values().removeIf(time->time<now-90000);
        var members=db.queryForList("select id as \"id\",full_name as \"name\" from users where not blocked order by full_name");
        members.removeIf(u->!active.containsKey(id(u)));
        return members;
    }

    @GetMapping("/leaderboard")
    String leaders(Model m) {
        m.addAttribute("leaders",db.queryForList("select * from learning_scores order by points desc,id limit 10"));
        return "leaders";
    }

    @GetMapping("/questions")
    String questions(Model m) {
        m.addAttribute("questions",db.queryForList("""
            select q.*,u.full_name,(select count(*) from answers where question_id=q.id) as amount,
            exists(select 1 from answers where question_id=q.id and accepted) as solved
            from questions q join users u on u.id=q.author_id order by q.id desc
            """));
        return "questions";
    }

    @PostMapping("/questions")
    String ask(@RequestParam String title,@RequestParam String body,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        require(!title.isBlank() && title.length()<=180 && !body.isBlank() && body.length()<=3000);
        return "redirect:/questions/"+insert("insert into questions(author_id,title,body) values(?,?,?)",id(me),title.strip(),body.strip());
    }

    @GetMapping("/questions/{key}")
    String question(@PathVariable long key,Model m) {
        m.addAttribute("question",one("select q.*,u.full_name from questions q join users u on q.author_id=u.id where q.id=?",key));
        m.addAttribute("answers",db.queryForList("select a.*,u.full_name from answers a join users u on a.author_id=u.id where question_id=? order by accepted desc,a.id",key));
        return "question";
    }

    @PostMapping("/questions/{key}/answer")
    String answer(@PathVariable long key,@RequestParam String body,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        require(!body.isBlank() && body.length()<=3000);
        one("select id from questions where id=?",key);
        insert("insert into answers(question_id,author_id,body) values(?,?,?)",key,id(me),body.strip());
        return "redirect:/questions/"+key;
    }

    @Transactional
    @PostMapping("/questions/{key}/accept/{answer}")
    String accept(@PathVariable long key,@PathVariable long answer,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(Objects.equals(one("select author_id from questions where id=? for update",key).get("author_id"),id(me)));
        db.update("update answers set accepted=false where question_id=?",key);
        check(db.update("update answers set accepted=true where question_id=? and id=? and author_id<>?",key,answer,id(me))==1);
        return "redirect:/questions/"+key;
    }

    @GetMapping("/quizzes")
    String quizzes(Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        m.addAttribute("quizzes",db.queryForList("""
            select q.id,q.title,u.full_name,(select count(*) from quiz_items where quiz_id=q.id) as amount,
            (select max(score) from attempts where quiz_id=q.id and user_id=?) as best
            from quizzes q join users u on u.id=q.author_id order by q.id desc
            """,id(me)));
        return "quizzes";
    }

    @GetMapping("/quizzes/new")
    String editor() {return "quiz-editor";}

    @PostMapping("/quizzes")
    @Transactional
    String createQuiz(@RequestParam String title,@RequestParam org.springframework.util.MultiValueMap<String,String> form,
                      @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        require(!title.isBlank()&&title.length()<=140);
        int n=form.getOrDefault("prompt",List.of()).size();
        require(n>=1&&n<=20);
        for(String field:List.of("a","b","c","correct")) require(form.getOrDefault(field,List.of()).size()==n);
        long quiz=insert("insert into quizzes(author_id,title) values(?,?)",id(me),title.strip());
        for(int i=0;i<n;i++) {
            String prompt=form.get("prompt").get(i).strip();
            String a=form.get("a").get(i).strip(),b=form.get("b").get(i).strip(),c=form.get("c").get(i).strip();
            String correct=form.get("correct").get(i);
            require(!prompt.isEmpty()&&prompt.length()<=400&&correct.matches("[012]"));
            require(List.of(a,b,c).stream().allMatch(s->!s.isEmpty()&&s.length()<=180)&&new HashSet<>(List.of(a,b,c)).size()==3);
            db.update("insert into quiz_items(quiz_id,prompt,opt_a,opt_b,opt_c,correct) values(?,?,?,?,?,?)",
                    quiz,prompt,a,b,c,Integer.parseInt(correct));
        }
        return "redirect:/quizzes/"+quiz;
    }

    @GetMapping("/quizzes/{key}")
    String attempt(@PathVariable long key,Model m) {
        m.addAttribute("quiz",one("select id,title from quizzes where id=?",key));
        m.addAttribute("items",db.queryForList("select id,prompt,opt_a,opt_b,opt_c from quiz_items where quiz_id=? order by id",key));
        return "quiz";
    }

    @PostMapping("/quizzes/{key}")
    @Transactional
    String grade(@PathVariable long key,@RequestParam Map<String,String> choices,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        var items=db.queryForList("select id,correct from quiz_items where quiz_id=?",key);
        require(!items.isEmpty());
        int score=0;
        for(var item:items) {
            String choice=choices.get("answer"+id(item));
            require(choice!=null&&choice.matches("[012]"));
            if(choice.equals(item.get("correct").toString())) score++;
        }
        long result=insert("insert into attempts(user_id,quiz_id,score,total) values(?,?,?,?)",id(me),key,score,items.size());
        return "redirect:/results/"+result;
    }

    private Map<String,Object> result(long key,long uid) {
        return one("""
            select a.*,q.title,(score*100>=total*70) as passed from attempts a
            join quizzes q on q.id=a.quiz_id where a.id=? and a.user_id=?
            """,key,uid);
    }

    @GetMapping("/results/{key}")
    String results(@PathVariable long key,Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        m.addAttribute("result",result(key,id(me)));
        return "result";
    }

    @GetMapping("/certificates")
    String certificates(Model m,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        m.addAttribute("results",db.queryForList("select a.*,q.title from attempts a join quizzes q on a.quiz_id=q.id where user_id=? order by a.id desc",id(me)));
        return "certificates";
    }

    @GetMapping("/certificates/{key}.pdf")
    @ResponseBody
    ResponseEntity<byte[]> certificate(@PathVariable long key,Locale locale,@ModelAttribute(value="me",binding=false) Map<String,Object> me) throws java.io.IOException {
        var r=result(key,id(me));
        check(Boolean.TRUE.equals(r.get("passed")));
        byte[] file=Certificate.create(messages.getMessage("certificate",null,locale),me.get("full_name").toString(),
                r.get("title").toString(),r.get("score")+" / "+r.get("total"),r.get("taken").toString().substring(0,10),key);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition","attachment; filename=KnowledgeHub-"+key+".pdf").body(file);
    }
}
