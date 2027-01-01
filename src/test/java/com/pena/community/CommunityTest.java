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
}
