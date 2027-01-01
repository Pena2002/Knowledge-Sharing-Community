package com.pena.community.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@Service
public class MediaService {
    private final JdbcTemplate db;
    public MediaService(JdbcTemplate db) { this.db=db; }

    public void store(long owner, String kind, MultipartFile file, boolean remove) {
        boolean avatar = kind.equals("avatar");
        String key = avatar ? "user_id" : "article_id";
        if (remove || file != null && !file.isEmpty())
            db.update("delete from media where "+key+"=? and kind=?", owner,kind);
        if (file == null || file.isEmpty()) return;
        try {
            byte[] bytes = file.getBytes();
            String mime;
            if (kind.equals("file")) {
                if (new String(bytes,0,Math.min(bytes.length,5),StandardCharsets.US_ASCII).equals("%PDF-"))
                    mime = "application/pdf";
                else if (file.getOriginalFilename()!=null && file.getOriginalFilename().toLowerCase().endsWith(".txt")
                        && StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).length()>0)
                    mime = "text/plain";
                else throw new IOException();
            } else {
                try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
                    var readers = ImageIO.getImageReaders(input);
                    if (!readers.hasNext()) throw new IOException();
                    var reader=readers.next();
                    try {
                        reader.setInput(input);
                        String format=reader.getFormatName().toLowerCase();
                        if (!Arrays.asList("jpeg","png").contains(format) ||
                                (long)reader.getWidth(0)*reader.getHeight(0) > (avatar ? 4000000 : 12000000)) throw new IOException();
                        var out=new ByteArrayOutputStream();
                        if (!ImageIO.write(reader.read(0),format,out) || out.size()>10000000) throw new IOException();
                        bytes=out.toByteArray();
                        mime="image/"+format;
                    } finally { reader.dispose(); }
                }
            }
            db.update("insert into media("+key+",kind,mime,payload) values(?,?,?,?)",owner,kind,mime,bytes);
        } catch (IOException | IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid upload");
        }
    }
}

