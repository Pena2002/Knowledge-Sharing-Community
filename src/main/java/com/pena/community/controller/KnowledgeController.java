package com.pena.community.controller;

import com.pena.community.service.MediaService;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Controller
public class KnowledgeController {
    private final JdbcTemplate db;
    private final MediaService media;
    private static final int PAGE = 8;
    private static final List<String> CATEGORIES=List.of("Education","Technology","Science","World Knowledge","Other");

    public KnowledgeController(JdbcTemplate db, MediaService media) {
        this.db=db;
        this.media=media;
    }

    static long id(Map<String,Object> row) { return ((Number)row.get("id")).longValue(); }
    static boolean admin(Map<String,Object> row) { return "ROLE_ADMIN".equals(row.get("role")); }
    static void check(boolean ok) { if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN); }

    @ModelAttribute("topics")
    List<String> topics() {
        var result=new ArrayList<>(CATEGORIES);
        result.addAll(db.queryForList("select label from topics order by label",String.class));
        return result;
    }

    private static final String SELECT = """
        select a.*, u.full_name as writer, u.bio as about,
        (select id from media where article_id=a.id and kind='cover') as cover,
        (select id from media where article_id=a.id and kind='file') as attachment,
        (select id from media where user_id=a.author_id) as avatar,
        (select count(*) from replies where article_id=a.id) as comments,
        (select count(*) from feedback where article_id=a.id and vote=1) as likes,
        (select count(*) from feedback where article_id=a.id and vote=-1) as dislikes,
        coalesce(f.vote,0) as rating, coalesce(f.saved,false) as bookmarked
        from knowledge_articles a left join users u on u.id=a.author_id
        left join feedback f on f.article_id=a.id and f.user_id=?
        """;

    static String localizedArticles() {
        String language=org.springframework.context.i18n.LocaleContextHolder.getLocale().getLanguage();
        if(!java.util.Set.of("tk","en","ru").contains(language))return "knowledge_articles";
        return """
            (select k.id,k.category,k.author,k.author_id,k.created_at,k.hits,k.stage,k.rich,k.featured,
             coalesce(t.title,k.title) as title,coalesce(t.content,k.content) as content,
             coalesce(t.tags,k.tags) as tags from knowledge_articles k
             left join article_texts t on t.article_id=k.id and t.lang='%s')
            """.formatted(language);
    }

    private Map<String,Object> displayArticle(long key,long viewer) {
        return db.queryForList(displayQuery()+" where a.id=?",viewer,key).stream().findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private String displayQuery(){
        return SELECT.replace("from knowledge_articles a","from "+localizedArticles()+" a");
    }

    private Map<String,Object> article(long key, long viewer) {
        return db.queryForList(SELECT+" where a.id=?",viewer,key).stream().findFirst()
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping({"/","/knowledge","/knowledge/my","/saved","/following"})
    String feed(@RequestParam(defaultValue="") String q, @RequestParam(defaultValue="") String category,
                @RequestParam(defaultValue="new") String sort, @RequestParam(defaultValue="0") int page,
                @ModelAttribute(value="me",binding=false) Map<String,Object> me, jakarta.servlet.http.HttpServletRequest request, Model model) {
        String path=request.getRequestURI();
        String section=switch(path) {
            case "/knowledge/my" -> "mine";
            case "/saved" -> "saved";
            case "/following" -> "following";
            default -> "explore";
        };
        String where=switch(section) {
            case "mine" -> "where a.author_id=?";
            case "saved" -> "where f.saved=true";
            case "following" -> "where exists(select 1 from follows where writer=a.author_id and fan=?)";
            default -> "where 1=1";
        };
        List<Object> args=new ArrayList<>();
        args.add(id(me));
        if (section.equals("mine") || section.equals("following")) args.add(id(me));
        if(!section.equals("mine")) where+=" and a.stage='live'";
        if (!q.isBlank()) {
            where+=" and locate(lower(?),lower(concat(a.title,' ',a.tags,' ',a.author,' ',a.content)))>0";
            args.add(q.trim());
        }
        if (topics().contains(category)) {
            where+=" and a.category=?";
            args.add(category);
        }
        page=Math.max(0,Math.min(page,1000000));
        String order=sort.equals("popular") ? " order by likes desc,a.hits desc,a.id desc" : " order by a.created_at desc,a.id desc";
        if(path.equals("/") && !sort.equals("popular")) order=" order by a.featured desc,a.created_at desc,a.id desc";
        args.add(PAGE+1);
        args.add(page*PAGE);
        var rows=db.queryForList(displayQuery()+where+order+" limit ? offset ?",args.toArray());
        model.addAttribute("more",rows.size()>PAGE);
        model.addAttribute("articles",rows.subList(0,Math.min(PAGE,rows.size())));
        model.addAttribute("page",page);
        model.addAttribute("query",q);
        model.addAttribute("selectedCategory",category);
        model.addAttribute("sort",sort);
        model.addAttribute("section",section);
        model.addAttribute("path",path);
        return "articles";
    }

    @GetMapping("/knowledge/new")
    String create(Model m) {
        var blank=new HashMap<String,Object>();
        for(String field:List.of("id","title","content","category","cover","attachment","rich","tags","stage")) blank.put(field,null);
        m.addAttribute("post",blank);
        return "create-article";
    }

    @GetMapping("/knowledge/{key}/edit")
    String edit(@PathVariable long key,@ModelAttribute(value="me",binding=false) Map<String,Object> me,Model m) {
        var item=article(key,id(me));
        check(Objects.equals(item.get("author_id"),id(me)));
        m.addAttribute("gallery",gallery(key));
        m.addAttribute("post",item);
        return "create-article";
    }

    private List<Long> gallery(long key) {
        return db.queryForList("select id from media where article_id=? and kind like 'photo%' order by kind",Long.class,key);
    }

    @PostMapping("/knowledge/save")
    @Transactional
    String save(@RequestParam String title,@RequestParam String category,@RequestParam(defaultValue="") String content,
                @RequestParam(defaultValue="") String rich,@RequestParam(defaultValue="") String tags,
                @RequestParam(defaultValue="publish") String intent,
                @RequestParam(required=false) List<MultipartFile> photos,
                @RequestParam(defaultValue="false") boolean removePhotos,
                @RequestParam(defaultValue="0") long key,@RequestParam(required=false) MultipartFile cover,
                @RequestParam(required=false) MultipartFile file,@RequestParam(defaultValue="false") boolean removeCover,
                @RequestParam(defaultValue="false") boolean removeFile,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        long uid=id(me);
        if(rich.length()>120000 || tags.length()>180) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        String clean=null;
        if(!rich.isBlank()) {
            var policy=new org.jsoup.safety.Safelist().addTags("p","div","br","b","strong","i","em","u","ol","ul","li","h2","h3","blockquote","pre","code","s");
            clean=org.jsoup.Jsoup.clean(rich,"",policy,new org.jsoup.nodes.Document.OutputSettings().prettyPrint(false));
            content=org.jsoup.Jsoup.parseBodyFragment(clean).text();
        }
        final String text=content.strip();
        if(title.isBlank()||title.length()>200||content.isBlank()||content.length()>20000||!topics().contains(category))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        boolean fresh=key==0;
        String previous=null;
        if(!fresh) {
            var old=article(key,uid);
            check(Objects.equals(old.get("author_id"),uid));
            previous=(String)old.get("stage");
        }
        boolean review=db.queryForObject("select count(*) from settings where setting_key='review' and enabled",Integer.class)>0;
        String stage=intent.equals("draft")?"draft":(!admin(me)&&(review||"rejected".equals(previous)||"pending".equals(previous))?"pending":"live");
        if(fresh) {
            var holder=new GeneratedKeyHolder();
            db.update(c->{
                var st=c.prepareStatement("insert into knowledge_articles(title,category,content,author_id,author,created_at) values(?,?,?,?,?,current_timestamp)",new String[]{"id"});
                st.setString(1,title.strip()); st.setString(2,category); st.setString(3,text);
                st.setLong(4,uid); st.setString(5,me.get("full_name").toString());
                return st;
            },holder);
            key=holder.getKey().longValue();

        } else {
            check(db.update("update knowledge_articles set title=?,category=?,content=? where id=? and author_id=?",
                    title.strip(),category,content.strip(),key,uid)==1);
        }
        if(!fresh)db.update("delete from article_texts where article_id=?",key);
        db.update("update knowledge_articles set stage=?,rich=?,tags=? where id=?",stage,clean,tags.strip(),key);
        if(stage.equals("live") && !"live".equals(previous)) notifyFollowers(db,key,uid);
        if(removePhotos) db.update("delete from media where article_id=? and kind like 'photo%'",key);
        if(photos!=null) {
            int count=gallery(key).size();
            for(var photo:photos) {
                if(photo.isEmpty()) continue;
                if(count>=5) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
                media.store(key,"photo"+count++,photo,false);
            }
        }
        media.store(key,"cover",cover,removeCover);
        media.store(key,"file",file,removeFile);
        if(!stage.equals("live")) return "redirect:/knowledge/my";
        return fresh ? "redirect:/knowledge" : "redirect:/read/"+key;
    }

    static void notifyFollowers(JdbcTemplate db,long key,long uid) {
        db.update("insert into notices(recipient,actor,article_id,event_type) select fan,writer,?,'published' from follows where writer=?",key,uid);
    }

    static void visible(Map<String,Object> post,Map<String,Object> me) {
        if(!"live".equals(post.get("stage")) && !Objects.equals(post.get("author_id"),id(me))
                && !(admin(me) && !"draft".equals(post.get("stage"))))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @GetMapping("/read/{key}")
    String read(@PathVariable long key,@ModelAttribute(value="me",binding=false) Map<String,Object> me,Model m,
                jakarta.servlet.http.HttpSession session) {
        long uid=id(me);
        var post=displayArticle(key,uid);
        visible(post,me);
        m.addAttribute("gallery",gallery(key));
        m.addAttribute("minutes",Math.max(1,(post.get("content").toString().length()+999)/1000));
        m.addAttribute("related",db.queryForList("select id,title from "+localizedArticles()+" related where category=? and stage='live' and id<>? order by hits desc,id desc limit 3",post.get("category"),key));
        if(admin(me)) m.addAttribute("reports",db.queryForList("select reason from reports where article_id=?",String.class,key));
        String marker="view-"+key;
        if ("live".equals(post.get("stage")) && session.getAttribute(marker)==null) {
            db.update("update knowledge_articles set hits=hits+1 where id=?",key);
            session.setAttribute(marker,true);
            post=displayArticle(key,uid);
        }
        m.addAttribute("post",post);
        m.addAttribute("subscribed",db.queryForObject("select count(*) from follows where fan=? and writer=?",Integer.class,uid,post.get("author_id"))>0);
        m.addAttribute("replies",db.queryForList("select r.*,u.full_name from replies r join users u on r.user_id=u.id where article_id=? order by r.id",key));
        return "read";
    }

    @PostMapping("/knowledge/{key}/delete")
    String delete(@PathVariable long key,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(db.update("delete from knowledge_articles where id=? and (author_id=? or ?=true)",key,id(me),admin(me))==1);
        return "redirect:/knowledge";
    }

    @PostMapping("/knowledge/{key}/action")
    @Transactional
    String action(@PathVariable long key,@RequestParam String action,@RequestParam(defaultValue="") String body,
                  @ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        long uid=id(me);
        var post=article(key,uid);
        check("live".equals(post.get("stage")));
        Long owner=(Long)post.get("author_id");
        String event=null;
        switch(action) {
            case "report" -> {
                check(owner!=uid && !body.isBlank() && body.length()<=500);
                db.update("merge into reports(article_id,reporter,reason) key(article_id,reporter) values(?,?,?)",key,uid,body.strip());
                return "redirect:/read/"+key+"?reported";
            }
            case "comment" -> {
                if(body.isBlank()||body.length()>2000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
                db.update("insert into replies(article_id,user_id,body) values(?,?,?)",key,uid,body.strip());
                event="commented";
            }
            case "follow" -> {
                check(owner!=null && owner!=uid);
                if(db.update("delete from follows where fan=? and writer=?",uid,owner)==0) {
                    db.update("insert into follows(fan,writer) values(?,?)",uid,owner);
                    event="followed";
                }
            }
            case "like","dislike","bookmark" -> {
                int vote=((Number)post.get("rating")).intValue();
                boolean saved=Boolean.TRUE.equals(post.get("bookmarked"));
                if(action.equals("bookmark")) saved=!saved;
                else {
                    int choice=action.equals("like")?1:-1;
                    vote=vote==choice ? 0 : choice;
                    if(vote==1) event="liked";
                }
                if(db.update("update feedback set vote=?,saved=? where article_id=? and user_id=?",vote,saved,key,uid)==0)
                    db.update("insert into feedback(article_id,user_id,vote,saved) values(?,?,?,?)",key,uid,vote,saved);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        if(event!=null && owner!=null && owner!=uid)
            db.update("insert into notices(recipient,actor,article_id,event_type) values(?,?,?,?)",owner,uid,key,event);
        return "redirect:/read/"+key;
    }

    @PostMapping("/read/{key}/remove/{reply}")
    String remove(@PathVariable long key,@PathVariable long reply,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        check(db.update("delete from replies where id=? and article_id=? and (user_id=? or ?=true)",reply,key,id(me),admin(me))==1);
        return "redirect:/read/"+key;
    }

    @GetMapping("/media/{key}")
    @ResponseBody
    ResponseEntity<byte[]> download(@PathVariable long key,@ModelAttribute(value="me",binding=false) Map<String,Object> me) {
        var parent=db.queryForList("select a.author_id,a.stage from media m join knowledge_articles a on a.id=m.article_id where m.id=?",key);
        if(!parent.isEmpty()) visible(parent.get(0),me);
        return db.query("select mime,payload from media where id=?",rs->{
            if(!rs.next()) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            String mime=rs.getString(1);
            var response=ResponseEntity.ok().contentType(MediaType.parseMediaType(mime));
            if(!mime.startsWith("image/")) response.header("Content-Disposition","attachment; filename=article-"+key+(mime.equals("text/plain")?".txt":".pdf"));
            return response.body(rs.getBytes(2));
        },key);
    }
}
