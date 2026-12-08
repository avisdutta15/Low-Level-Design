package com.lld.urlshortener.entities;

import com.lld.urlshortener.generator.CodeGenerator;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

public class URLShortenerService {
    private final ConcurrentHashMap<String, ShortURL> codeToUrl = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, String> longToCode = new ConcurrentHashMap<>(); // dedup
    private final CodeGenerator generator;
    private static final String BASE_URL = "https://short.ly/";
    private static final int MAX_RETRY = 10;

    public URLShortenerService(CodeGenerator generator) {
        this.generator = generator;
    }

    //  Shorten a URL 
    public ShortURL shorten(String longUrl, String userId, Long ttlMinutes) {
        if (longUrl == null || longUrl.isBlank()) throw new RuntimeException("URL cannot be empty");

        // Dedup: if same URL already shortened, return existing
        String existingCode = longToCode.get(longUrl);
        if (existingCode != null) {
            ShortURL existing = codeToUrl.get(existingCode);
            if (existing != null && !existing.isExpired()) {
                System.out.println("[URL] Dedup -- reusing code: " + existingCode);
                return existing;
            }
        }

        // Generate code with collision retry
        String code = null;
        for (int i = 0; i < MAX_RETRY; i++) {
            String candidate = generator.generate(longUrl);
            if (!codeToUrl.containsKey(candidate)) {
                code = candidate;
                break;
            }
            System.out.println("[URL] Collision on '" + candidate + "', retrying...");
        }
        if (code == null) throw new RuntimeException("Failed to generate unique code after " + MAX_RETRY + " retries");

        LocalDateTime expiresAt = (ttlMinutes != null && ttlMinutes > 0)
                ? LocalDateTime.now().plusMinutes(ttlMinutes) : null;

        ShortURL shortUrl = new ShortURL(code, longUrl, userId, expiresAt);
        codeToUrl.put(code, shortUrl);
        longToCode.put(longUrl, code);

        System.out.println("[URL] Shortened: " + longUrl + " > " + BASE_URL + code);
        return shortUrl;
    }

    // Shorten without TTL
    public ShortURL shorten(String longUrl, String userId) {
        return shorten(longUrl, userId, null);
    }

    //  Custom alias 
    public ShortURL shortenWithAlias(String longUrl, String userId, String customCode, Long ttlMinutes) {
        if (customCode == null || customCode.isBlank()) throw new RuntimeException("Custom code cannot be empty");
        if (codeToUrl.containsKey(customCode)) throw new RuntimeException("Code '" + customCode + "' already taken");

        LocalDateTime expiresAt = (ttlMinutes != null && ttlMinutes > 0)
                ? LocalDateTime.now().plusMinutes(ttlMinutes) : null;

        ShortURL shortUrl = new ShortURL(customCode, longUrl, userId, expiresAt);
        codeToUrl.put(customCode, shortUrl);
        longToCode.put(longUrl, customCode);

        System.out.println("[URL] Custom alias: " + longUrl + " > " + BASE_URL + customCode);
        return shortUrl;
    }

    //  Resolve (redirect) -- lazy TTL check + analytics 
    public String resolve(String code) {
        ShortURL shortUrl = codeToUrl.get(code);
        if (shortUrl == null) return null;

        // Lazy TTL check
        if (shortUrl.isExpired()) {
            codeToUrl.remove(code);
            longToCode.remove(shortUrl.getLongUrl());
            System.out.println("[URL] Code '" + code + "' expired, removed");
            return null;
        }

        shortUrl.incrementClicks(); // atomic
        return shortUrl.getLongUrl();
    }

    //  Delete 
    public boolean delete(String code) {
        ShortURL removed = codeToUrl.remove(code);
        if (removed == null) return false;
        longToCode.remove(removed.getLongUrl());
        System.out.println("[URL] Deleted: " + code);
        return true;
    }

    //  Analytics 
    public ShortURL getStats(String code) {
        return codeToUrl.get(code);
    }

    //  List all URLs for a user 
    public List<ShortURL> getUrlsForUser(String userId) {
        List<ShortURL> result = new ArrayList<>();
        for (ShortURL url : codeToUrl.values()) {
            if (url.getUserId().equals(userId)) result.add(url);
        }
        return result;
    }

    public int totalUrls() { return codeToUrl.size(); }
}
