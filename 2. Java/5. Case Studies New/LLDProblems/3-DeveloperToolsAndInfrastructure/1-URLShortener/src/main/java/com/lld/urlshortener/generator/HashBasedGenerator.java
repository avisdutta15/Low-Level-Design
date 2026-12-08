package com.lld.urlshortener.generator;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

// MD5 hash of URL > take first 6 chars of base62 encoding
// Same URL always produces same code (idempotent)
// Collision possible -- service handles retry with salt
public class HashBasedGenerator implements CodeGenerator {
    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    @Override
    public String generate(String longUrl) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] hash = md.digest(longUrl.getBytes(StandardCharsets.UTF_8));
            // Convert first 8 bytes to a long, then base62 encode
            long num = 0;
            for (int i = 0; i < 8; i++) {
                num = (num << 8) | (hash[i] & 0xFF);
            }
            if (num < 0) num = -num; // ensure positive
            return encode(num).substring(0, Math.min(6, encode(num).length()));
        } catch (Exception e) {
            throw new RuntimeException("Hash generation failed", e);
        }
    }

    private String encode(long num) {
        if (num == 0) return "0";
        StringBuilder sb = new StringBuilder();
        while (num > 0) {
            sb.append(BASE62.charAt((int)(num % 62)));
            num /= 62;
        }
        return sb.reverse().toString();
    }
}
