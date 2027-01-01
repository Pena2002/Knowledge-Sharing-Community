package com.pena.community.config;

import com.pena.community.repository.UserRepository;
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
    UserDetailsService accounts(UserRepository users) {
        return email -> users.findByEmailIgnoreCase(email.trim())
                .map(account -> User.withUsername(account.getEmail())
                        .password(account.getPassword()).roles("USER").build())
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/register", "/knowledge", "/css/**",
                        "/robots.txt", "/sitemap.xml", "/error").permitAll()
                .anyRequest().hasRole("USER"))
                .formLogin(form -> form.loginPage("/login").usernameParameter("email")
                        .defaultSuccessUrl("/dashboard", true))
                .logout(logout -> logout.logoutSuccessUrl("/").permitAll())
                .build();
    }
}
