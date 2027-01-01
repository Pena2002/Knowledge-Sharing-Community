package com.pena.community.config;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean
    BCryptPasswordEncoder encoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService accounts(JdbcTemplate db) {
        return email -> db.query("select email,password,blocked from users where lower(email)=lower(?)",
                (row,index) -> User.withUsername(row.getString("email"))
                        .disabled(row.getBoolean("blocked")).password(row.getString("password"))
                        .roles("USER").build(),email.trim())
                .stream().findFirst()
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers(org.springframework.http.HttpMethod.POST, "/questions", "/questions/**", "/quizzes", "/quizzes/**").authenticated()
                .requestMatchers("/", "/login", "/register", "/knowledge", "/css/**", "/js/**", "/read/*", "/media/*", "/people", "/people/*", "/api/search", "/leaderboard", "/questions", "/questions/*", "/quizzes",
                        "/robots.txt", "/sitemap.xml", "/error").permitAll()
                .anyRequest().hasRole("USER"))
                .formLogin(form -> form.loginPage("/login").usernameParameter("email")
                        .defaultSuccessUrl("/dashboard", true))
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll())
                .build();
    }
}
