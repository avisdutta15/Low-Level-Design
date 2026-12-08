package com.lld.urlshortener.generator;

import java.util.concurrent.ThreadLocalRandom;

// Random 6-char base62 string
// Unpredictable but needs collision check (done by URLShortenerService)
public class RandomBase62Generator implements CodeGenerator {
    private static final String BASE62 = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final int CODE_LENGTH = 6;

    @Override
    public String generate(String longUrl) {
        StringBuilder sb = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            sb.append(BASE62.charAt(ThreadLocalRandom.current().nextInt(62)));
        }
        return sb.toString();
    }
}
