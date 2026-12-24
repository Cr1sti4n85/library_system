package com.soracel.library_system.common.cookies;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseCookie;

@AllArgsConstructor
public class CookieGenerator {

    private static final int COOKIE_ACCESS_EXPIRATION_TIME_IN_SEC = 300;
    private static final int COOKIE_REFRESH_EXPIRATION_TIME_IN_SEC = 86400;

    public static void createAccessCookie(HttpServletResponse response, String token){
        createCookie(response, token, "access-token",
                COOKIE_ACCESS_EXPIRATION_TIME_IN_SEC, "/");
    }
    public static void createRefreshCookie(HttpServletResponse response, String token){
        createCookie(response, token, "refresh-token",
                COOKIE_REFRESH_EXPIRATION_TIME_IN_SEC, "/api/auth/refresh");

    }

    private static void createCookie(HttpServletResponse response, String token, String cookieName,
                                     int maxAge, String path) {
        var cookie = new Cookie(cookieName, token);
        cookie.setHttpOnly(true);
        cookie.setPath(path);
        cookie.setMaxAge(maxAge);
//      cookie.setSecure(true);
        response.addCookie(cookie);
    }

    public static String createExpiredCookie(String name, String path){
        return ResponseCookie.from(name, "")
                .path(path)
                .httpOnly(true)
//                .secure(true)
                .maxAge(0)
                .build()
                .toString();
    }
}
