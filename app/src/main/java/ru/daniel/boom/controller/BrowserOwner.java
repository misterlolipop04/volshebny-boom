package ru.daniel.boom.controller;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;

/** Идентификатор браузера без регистрации. В базе хранится только SHA-256 токена. */
@Component
public class BrowserOwner {
    private static final String COOKIE = "boom_owner";
    private final SecureRandom random = new SecureRandom();
    private final boolean secureCookie;

    public BrowserOwner(@Value("${boom.cookie.secure:false}") boolean secureCookie) {
        this.secureCookie = secureCookie;
    }

    public String resolve(HttpServletRequest request, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "private, no-store");
        String token = null;
        Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (Cookie cookie : cookies) {
                if (COOKIE.equals(cookie.getName()) && validToken(cookie.getValue())) {
                    token = cookie.getValue();
                    break;
                }
            }
        }
        if (token == null) {
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            var cookie = ResponseCookie.from(COOKIE, token)
                .httpOnly(true).secure(secureCookie || request.isSecure()).sameSite("Strict")
                .path("/").maxAge(Duration.ofDays(365)).build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        }
        return hash(token);
    }

    private boolean validToken(String token) {
        return token != null && token.matches("[A-Za-z0-9_-]{43}");
    }

    static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 недоступен", e);
        }
    }
}
