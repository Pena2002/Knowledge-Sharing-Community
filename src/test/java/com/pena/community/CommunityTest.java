package com.pena.community;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:community;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa", "spring.datasource.password=", "site.url=https://example.org"})
@AutoConfigureMockMvc
class CommunityTest {
    @Autowired MockMvc mvc;

    MockHttpSession publish(String name) throws Exception {
        String email = name + "@example.org";
        mvc.perform(post("/register").with(csrf()).param("fullName", name)
                .param("email", email).param("password", "example-pass").param("role", "ROLE_ADMIN"))
                .andExpect(redirectedUrl("/login"));
        var session = (MockHttpSession) mvc.perform(post("/login").with(csrf())
                .param("email", email).param("password", "example-pass"))
                .andExpect(redirectedUrl("/dashboard")).andReturn().getRequest().getSession();
        mvc.perform(post("/knowledge/save").session(session).with(csrf())
                .param("title", name + " Education").param("authorId", "1")
                .param("category", "Science").param("content", "<script>test</script>"))
                .andExpect(redirectedUrl("/knowledge"));
        return session;
    }

    @Test
    void accountsAndSearch() throws Exception {
        var alice = publish("Alice");
        var bob = publish("Bob");
        mvc.perform(get("/knowledge/my").session(alice)).andExpect(content().string(
                allOf(containsString("Alice Education"), not(containsString("Bob Education")))));
        mvc.perform(get("/profile").session(bob)).andExpect(content().string(
                allOf(containsString("Bob@example.org".toLowerCase()), not(containsString("alice@")))));
        for (String q : new String[]{"", "   ", "education"}) {
            mvc.perform(get("/knowledge").param("q", q)).andExpect(content().string(allOf(
                    containsString("Alice Education"), containsString("Bob Education"),
                    containsString("&lt;script&gt;"))));
        }
        mvc.perform(get("/knowledge").param("q", "Physics"))
                .andExpect(content().string(containsString("No articles found")));
        for (String[] language : new String[][]{{"en","Home"},{"tk","Baş sahypa"},{"ru","Главная"},{"zh","首页"}}) {
            for (String path : new String[]{"/","/login","/register","/dashboard","/knowledge",
                    "/knowledge/my","/profile","/knowledge/new"}) {
                mvc.perform(get(path).session(alice).param("lang", language[0])).andExpect(status().isOk())
                        .andExpect(content().string(allOf(containsString(language[1]),not(containsString("??")))));
            }
        }
        mvc.perform(post("/logout").session(alice).with(csrf())).andExpect(redirectedUrl("/"));
        org.junit.jupiter.api.Assertions.assertTrue(alice.isInvalid());
    }

    @Test
    void accessAndDiscovery() throws Exception {
        for (String path : new String[]{"/dashboard","/profile","/knowledge/my","/knowledge/new"}) {
            mvc.perform(get(path)).andExpect(redirectedUrlPattern("**/login"));
        }
        mvc.perform(post("/knowledge/save")).andExpect(status().isForbidden());
        mvc.perform(get("/robots.txt")).andExpect(content().string(containsString("https://example.org/sitemap.xml")));
        mvc.perform(get("/sitemap.xml")).andExpect(xpath("count(//*[local-name()='loc'])").number(2.0));
    }

    @Autowired org.springframework.jdbc.core.JdbcTemplate db;

    @Test
    @org.springframework.test.annotation.DirtiesContext
    void community() throws Exception {
        var writer=publish("Writer");
        var reader=publish("Reader");
        Long key=db.queryForObject("select id from knowledge_articles where title='Writer Education'",Long.class);
        String read="/read/"+key;
        String path="/knowledge/"+key;
        mvc.perform(get(read)).andExpect(status().isOk());
        mvc.perform(get(read).session(reader)).andExpect(status().isOk());
        mvc.perform(get(path+"/edit").session(reader)).andExpect(status().isForbidden());
        mvc.perform(post(path+"/delete").with(csrf()).session(reader)).andExpect(status().isForbidden());
        mvc.perform(get("/admin").session(reader)).andExpect(status().isForbidden());
        mvc.perform(get(path+"/edit").session(writer)).andExpect(status().isOk());
        for(String action:new String[]{"like","dislike","bookmark","follow","comment"}) {
            mvc.perform(post(path+"/action").session(reader).with(csrf()).param("action",action).param("body","Good read"))
                    .andExpect(redirectedUrl(read));
        }
        for(String list:new String[]{"/saved","/following","/notices"}) {
            mvc.perform(get(list).session(list.equals("/notices")?writer:reader))
                    .andExpect(content().string(containsString("Writer Education")));
        }
        mvc.perform(get(read).session(reader)).andExpect(content().string(containsString("Good read")));
        org.junit.jupiter.api.Assertions.assertEquals(-1,db.queryForObject("select vote from feedback where article_id=?",Integer.class,key));
        org.junit.jupiter.api.Assertions.assertEquals(2,db.queryForObject("select hits from knowledge_articles where id=?",Integer.class,key));
        byte[] png=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        mvc.perform(multipart("/profile").file("avatar",png).param("fullName","New Name").param("bio","Researcher")
                .session(writer).with(csrf())).andExpect(redirectedUrl("/profile?done"));
        mvc.perform(multipart("/knowledge/save").file("cover",png)
                .file(new org.springframework.mock.web.MockMultipartFile("file","test.txt","text/plain","hello".getBytes()))
                .param("title","Revised").param("key",key.toString()).param("category","Technology").param("content","Revision")
                .session(writer).with(csrf())).andExpect(redirectedUrl(read));
        mvc.perform(get(read)).andExpect(content().string(allOf(containsString("Revised"),containsString("Researcher"),containsString("New Name"))));
        var file=db.queryForObject("select id from media where article_id=? and kind='file'",Long.class,key);
        mvc.perform(get("/media/"+file)).andExpect(content().string("hello"));
        db.update("update users set role='ROLE_ADMIN' where email='writer@example.org'");
        mvc.perform(get("/admin").session(writer)).andExpect(content().string(containsString("reader@example.org")));
        mvc.perform(post(path+"/delete").session(writer).with(csrf())).andExpect(redirectedUrl("/knowledge"));
        mvc.perform(get(read)).andExpect(status().isNotFound());
        mvc.perform(get("/media/"+file)).andExpect(status().isNotFound());
        mvc.perform(post("/password").session(reader).with(csrf()).param("current","example-pass")
                .param("replacement","changed-test")).andExpect(redirectedUrl("/login"));
        mvc.perform(post("/login").with(csrf()).param("email","reader@example.org").param("password","changed-test"))
                .andExpect(redirectedUrl("/dashboard"));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void paginationAndFiles() throws Exception {
        var member=publish("Paginator");
        for(int i=0;i<9;i++)
            mvc.perform(post("/knowledge/save").session(member).with(csrf()).param("title","Series "+i)
                    .param("category","Other").param("content","Page body")).andExpect(redirectedUrl("/knowledge"));
        db.update("update knowledge_articles set hits=100 where title='Series 0'");
        mvc.perform(get("/knowledge").param("q","Series").param("category","Other").param("sort","popular"))
                .andExpect(content().string(allOf(containsString("Series 0"),containsString("page=1"))));
        mvc.perform(get("/knowledge").param("q","Series").param("page","1"))
                .andExpect(content().string(allOf(containsString("Series 0"),not(containsString("Series 8")))));
        mvc.perform(multipart("/knowledge/save").file("file","%PDF-1.7".getBytes()).session(member).with(csrf())
                .param("title","Download").param("content","File").param("category","Other"))
                .andExpect(redirectedUrl("/knowledge"));
        var pdf=db.queryForObject("select id from media where mime='application/pdf'",Long.class);
        mvc.perform(get("/media/"+pdf)).andExpect(header().string("Content-Disposition",containsString("attachment")))
                .andExpect(content().contentType("application/pdf"));
    }

    private long memberId(String name) {
        return db.queryForObject("select id from users where full_name=?",Long.class,name);
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void privateLettersAndProfiles() throws Exception {
        var a=publish("Annie");
        var b=publish("Ben");
        var c=publish("Carol");
        long aid=memberId("Annie"),bid=memberId("Ben");
        mvc.perform(get("/people")).andExpect(status().isOk()).andExpect(content().string(containsString("Ben")));
        mvc.perform(get("/people/"+bid)).andExpect(content().string(allOf(containsString("Ben Education"),not(containsString("ben@example.org")))));
        mvc.perform(post("/subscribe/"+bid).session(a).with(csrf())).andExpect(redirectedUrl("/people/"+bid));
        mvc.perform(get("/notices").session(b)).andExpect(content().string(containsString("Annie")));
        mvc.perform(post("/messages/"+bid).session(a).with(csrf()).param("body","Private hello").param("sender","88"))
                .andExpect(redirectedUrl("/messages/"+bid));
        mvc.perform(get("/messages").session(b)).andExpect(status().isOk());
        mvc.perform(get("/messages/"+aid).session(c)).andExpect(content().string(not(containsString("Private hello"))));
        mvc.perform(get("/messages/"+bid+"/updates").param("after","0").session(c)).andExpect(content().json("[]"));
        mvc.perform(get("/messages/"+aid+"/updates").param("after","0").session(b))
                .andExpect(content().string(containsString("Private hello")));
        mvc.perform(get("/messages/"+aid).session(b)).andExpect(content().string(containsString("Private hello")));
        mvc.perform(post("/admin/member/"+bid).session(c).with(csrf()).param("blocked","true")).andExpect(status().isForbidden());
        db.update("update users set role='ROLE_ADMIN' where id=?",aid);
        mvc.perform(post("/admin/member/"+bid).session(a).with(csrf()).param("blocked","true")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/messages").session(b)).andExpect(status().isForbidden());
        mvc.perform(post("/login").with(csrf()).param("email","ben@example.org").param("password","example-pass"))
                .andExpect(redirectedUrl("/login?error"));
        mvc.perform(post("/admin/member/"+bid).session(a).with(csrf()).param("blocked","false")).andExpect(status().is3xxRedirection());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void editorialWorkflow() throws Exception {
        var admin=publish("Moderator");
        var writer=publish("Journalist");
        db.update("update users set role='ROLE_ADMIN' where id=?",memberId("Moderator"));
        mvc.perform(post("/admin/topic").session(admin).with(csrf()).param("label","Music")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/").session(writer)).andExpect(content().string(containsString("Music")));
        mvc.perform(post("/admin/review").session(admin).with(csrf()).param("enabled","true")).andExpect(status().is3xxRedirection());
        var png=java.util.Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=");
        String rich="<h2>Example</h2><b onclick='bad()'>Testing</b><script>bad()</script>";
        mvc.perform(multipart("/knowledge/save").file("photos",png).file("photos",png).param("title","Secret draft")
                .param("category","Music").param("rich",rich).param("intent","draft").session(writer).with(csrf()))
                .andExpect(redirectedUrl("/knowledge/my"));
        long key=db.queryForObject("select id from knowledge_articles where title='Secret draft'",Long.class);
        var image=db.queryForObject("select min(id) from media where article_id=?",Long.class,key);
        mvc.perform(get("/media/"+image)).andExpect(status().isNotFound());
        mvc.perform(get("/read/"+key).session(admin)).andExpect(status().isNotFound());
        mvc.perform(get("/knowledge")).andExpect(content().string(not(containsString("Secret draft"))));
        mvc.perform(get("/knowledge/my").session(writer)).andExpect(content().string(containsString("Secret draft")));
        mvc.perform(get("/knowledge/"+key+"/edit").session(writer)).andExpect(content().string(
                allOf(containsString("<b>Testing</b>"),not(containsString("bad()")))));
        mvc.perform(post("/knowledge/save").session(writer).with(csrf()).param("key",""+key).param("title","Review article")
                .param("category","Music").param("tags","#melody").param("rich",rich)).andExpect(redirectedUrl("/knowledge/my"));
        mvc.perform(get("/read/"+key)).andExpect(status().isNotFound());
        mvc.perform(get("/admin").session(admin)).andExpect(content().string(containsString("Review article")));
        String path="/admin/article/"+key;
        mvc.perform(post(path).with(csrf()).session(writer).param("action","approve")).andExpect(status().isForbidden());
        mvc.perform(post(path).with(csrf()).session(admin).param("action","approve")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/media/"+image)).andExpect(status().isOk());
        mvc.perform(get("/knowledge").param("q","melody")).andExpect(content().string(containsString("Review article")));
        mvc.perform(post("/knowledge/"+key+"/action").session(admin).with(csrf()).param("action","report")
                .param("body","Needs review")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/read/"+key).session(admin)).andExpect(content().string(containsString("Needs review")));
        for(String action:new String[]{"feature","resolve","reject"})
            mvc.perform(post(path).with(csrf()).session(admin).param("action",action)).andExpect(status().is3xxRedirection());
        mvc.perform(get("/read/"+key)).andExpect(status().isNotFound());
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void quizAndCertificate() throws Exception {
        var s=publish("QuizStudent");
        var other=publish("QuizOther");
        mvc.perform(post("/quizzes").session(s).with(csrf()).param("title","Web quiz")
                .param("prompt","HTML?").param("a","Markup").param("b","Color").param("c","Database").param("correct","0"))
                .andExpect(status().is3xxRedirection());
        long quiz=db.queryForObject("select max(id) from quizzes",Long.class);
        long item=db.queryForObject("select max(id) from quiz_items",Long.class);
        mvc.perform(get("/quizzes/"+quiz).session(s)).andExpect(status().isOk());
        for(String value:new String[]{"1","0","0"}){
            mvc.perform(post("/quizzes/"+quiz).session(s).with(csrf()).param("answer"+item,value)).andExpect(status().is3xxRedirection());
            long id=db.queryForObject("select max(id) from attempts",Long.class);
            mvc.perform(get("/results/"+id).session(s)).andExpect(status().isOk());
            String url="/certificates/"+id+".pdf";
            mvc.perform(get(url).session(other)).andExpect(status().isNotFound());
            mvc.perform(get(url).session(s)).andExpect(value.equals("1")?status().isForbidden():status().isOk());
        }
        org.junit.jupiter.api.Assertions.assertEquals(30L,db.queryForObject("select points from learning_scores where full_name='QuizStudent'",Long.class));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void bestAnswer() throws Exception {
        var owner=publish("Asker");
        var helper=publish("Helper");
        mvc.perform(post("/questions").session(owner).with(csrf()).param("title","CSS").param("body","Why?")).andExpect(status().is3xxRedirection());
        String path="/questions/"+db.queryForObject("select max(id) from questions",Long.class);
        mvc.perform(post(path+"/answer").session(helper).with(csrf()).param("body","Explanation")).andExpect(status().is3xxRedirection());
        String accept=path+"/accept/"+db.queryForObject("select max(id) from answers",Long.class);
        mvc.perform(post(accept).session(helper).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(accept).session(owner).with(csrf())).andExpect(status().is3xxRedirection());
        mvc.perform(get(path)).andExpect(content().string(containsString("Best answer")));
    }
}
