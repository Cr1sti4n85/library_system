package com.soracel.library_system.oauth;

import com.soracel.library_system.configurations.JwtUtil;
import com.soracel.library_system.domain.AuthProvider;
import com.soracel.library_system.model.User;
import com.soracel.library_system.repository.UserRepository;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class OAuth2SuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtUtil  jwtUtil;
    private static final int COOKIE_ACCESS_EXPIRATION_TIME_IN_SEC = 300;
    private static final int COOKIE_REFRESH_EXPIRATION_TIME_IN_SEC = 86400;

    @Override
    public void onAuthenticationSuccess(@NonNull HttpServletRequest request,
                                        @NonNull HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        OAuth2User oAuth2User = (OAuth2User) authentication.getPrincipal();

        if (oAuth2User != null) {
            String email = oAuth2User.getAttribute("email");
            String name = oAuth2User.getAttribute("name");

            User user = userRepository.findByEmail(email)
                    .orElseGet(() -> userRepository.save(User.createFromOAuth(email, name, AuthProvider.GOOGLE)));

            String accessToken = jwtUtil.generateAccessToken(user);
            String refreshToken = jwtUtil.generateRefreshToken(user);
            createAccessCookie(response, accessToken);
            createRefreshCookie(response, refreshToken);


            // invalidate session
            HttpSession session = request.getSession(false);
            if (session != null) session.invalidate();
            response.sendRedirect("http://localhost:5173"); //TODO change frontend url
        }

    }

    private void createAccessCookie(HttpServletResponse response, String token){
        createCookie(response, token, "access-token",
                COOKIE_ACCESS_EXPIRATION_TIME_IN_SEC, "/");
    }
    private void createRefreshCookie(HttpServletResponse response, String token){
        createCookie(response, token, "refresh-token",
                COOKIE_REFRESH_EXPIRATION_TIME_IN_SEC, "api/auth/refresh");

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
}