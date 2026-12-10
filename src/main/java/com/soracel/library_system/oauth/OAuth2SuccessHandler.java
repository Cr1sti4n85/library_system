package com.soracel.library_system.oauth;

import com.soracel.library_system.common.cookies.CookieGenerator;
import com.soracel.library_system.configurations.JwtUtil;
import com.soracel.library_system.domain.AuthProvider;
import com.soracel.library_system.model.User;
import com.soracel.library_system.repository.UserRepository;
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
            CookieGenerator.createAccessCookie(response, accessToken);
            CookieGenerator.createRefreshCookie(response, refreshToken);


            // invalidate session
            HttpSession session = request.getSession(false);
            if (session != null) session.invalidate();
            response.sendRedirect("http://localhost:5173"); //TODO change frontend url
        }

    }

}