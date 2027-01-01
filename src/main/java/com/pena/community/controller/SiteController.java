package com.pena.community.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

@RestController
public class SiteController {
    private final String base;

    public SiteController(@Value("${site.url}") String base) {
        if (!base.matches("https?://[a-zA-Z0-9.-]+(:[0-9]+)?/?")) {
            throw new IllegalArgumentException("Invalid PUBLIC_URL");
        }
        this.base = base.replaceFirst("/$", "");
    }

    @GetMapping(value = "/robots.txt", produces = "text/plain")
    String robots() {
        return "User-agent: *\nAllow: /\nDisallow: /dashboard\nDisallow: /profile\n"
                + "Disallow: /knowledge/my\nDisallow: /knowledge/new\nSitemap: " + base + "/sitemap.xml\n";
    }

    @GetMapping(value = "/sitemap.xml", produces = "application/xml")
    String sitemap() {
        return """
                <urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">
                    <url><loc>%s/</loc></url>
                    <url><loc>%s/knowledge</loc></url>
                </urlset>
                """.formatted(base, base);
    }
}
