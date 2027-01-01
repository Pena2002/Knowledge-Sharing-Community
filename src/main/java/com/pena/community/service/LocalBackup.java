package com.pena.community.service;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import java.nio.file.*;
import java.io.IOException;
import java.util.Comparator;

@Configuration
@EnableScheduling
public class LocalBackup {
    private final JdbcTemplate db;
    private final boolean local;
    private final String folder;
    public LocalBackup(JdbcTemplate db, @Value("${spring.datasource.url}") String url) {
        this.db = db;
        folder=url.contains("/exam-demo-zh;") ? "backups/demo" : "backups";
        local = url.startsWith("jdbc:h2:file:");
    }

    @Scheduled(initialDelay = 10000, fixedDelay = 3600000)
    public synchronized void backup() throws IOException {
        if (!local) return;
        Path dir = Files.createDirectories(Path.of(folder));
        String name = "community-" + System.currentTimeMillis();
        db.execute("BACKUP TO '" + folder + "/" + name + ".part'");
        Files.move(dir.resolve(name + ".part"), dir.resolve(name + ".zip"));
        try (var files = Files.list(dir)) {
            for (Path old : files.filter(p -> p.getFileName().toString().matches("community-[0-9]+[.]zip"))
                    .sorted(Comparator.reverseOrder()).skip(24).toList()) {
                Files.delete(old);
            }
        }
    }
}
