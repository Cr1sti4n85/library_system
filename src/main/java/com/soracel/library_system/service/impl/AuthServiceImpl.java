package com.soracel.library_system.service.impl;

import com.soracel.library_system.configurations.JwtUtil;
import com.soracel.library_system.domain.EmailType;
import com.soracel.library_system.exception.ExpiredTokenException;
import com.soracel.library_system.exception.InactiveAccountException;
import com.soracel.library_system.exception.InvalidCredentialsException;
import com.soracel.library_system.exception.InvalidEmailException;
import com.soracel.library_system.mapper.UserMapper;
import com.soracel.library_system.model.AccountActivationToken;
import com.soracel.library_system.model.PasswordResetToken;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.response.ApiResponse;
import com.soracel.library_system.payload.response.AuthResponse;
import com.soracel.library_system.repository.AccountActivationTokenRepository;
import com.soracel.library_system.repository.PasswordResetTokenRepository;
import com.soracel.library_system.repository.UserRepository;
import com.soracel.library_system.service.ActivationTokenService;
import com.soracel.library_system.service.AuthService;
import com.soracel.library_system.service.EmailService;
import com.soracel.library_system.service.ResetTokenService;
import com.soracel.library_system.utils.TokenGenerationUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil  jwtUtil;
    private final CustomUserServiceImpl customUserService;
    private final AuthenticationManager  authenticationManager;
    private final PasswordResetTokenRepository  passwordResetTokenRepository;
    private final AccountActivationTokenRepository activationTokenRepository;
    private final EmailService emailService;
    private final ResetTokenService  resetTokenService;
    private final ActivationTokenService  activationTokenService;
    @Value("${websiteUrl}")
    private String websiteUrl;
    private static final int COOKIE_ACCESS_EXPIRATION_TIME_IN_SEC = 300;
    private static final int COOKIE_REFRESH_EXPIRATION_TIME_IN_SEC = 86400;

    @Transactional
    public AuthResponse signup(UserDTO request) {
        Optional<User> user = userRepository
                .findByEmail(request.getEmail());

        if  (user.isPresent()) {
            throw  new InvalidEmailException("Email ya existe");
        }
        request.setPassword(passwordEncoder.encode(request.getPassword()));
        request.setLastLogin(LocalDateTime.now());

        User newUser = UserMapper.toEntity(request);
        User savedUser = userRepository.save(newUser);

        String token = activationTokenService.createToken(savedUser);

        emailService.registerEmailData(request.getEmail(), EmailType.ACCOUNT_ACTIVATION, Map.of(
                "name", savedUser.getFullName(),
                "activationLink", websiteUrl + "/activate-user/" + token
        ));

        return  AuthResponse.builder()
                .message("Registro correcto. Se ha enviado un correo a tu dirección para activar tu cuenta")
                .title("Bienvenido")
                .user(UserMapper.toDTO(newUser))
                .build();
    }

    public AuthResponse login(String username, String password, HttpServletResponse response) {

        User user = userRepository
                .findByEmail(username)
                .orElseThrow(() -> new InvalidEmailException("Email inválido"));

        if (!user.isActive()) {
            throw new InactiveAccountException("Debes activar tu cuenta para iniciar sesión");
        }
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));
        String accessToken = jwtUtil.generateAccessToken(user);
        String refreshToken = jwtUtil.generateRefreshToken(user);

        //update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        createAccessCookie(response, accessToken);
        createRefreshCookie(response, refreshToken);

        return AuthResponse.builder()
                .title("Inicio de sesión exitoso")
                .message("Bienvenido " + username)
//                .jwt(token)
                .user(UserMapper.toDTO(user))
                .build();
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

    private Authentication authenticate(String username, String password) {
        UserDetails userDetails = customUserService.loadUserByUsername(username);

        if (!passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new InvalidCredentialsException("Las credenciales de acceso no son válidas");
        }

        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }


    @Transactional
    public ApiResponse activateAccount(String activationToken) {
        String tokenHash = TokenGenerationUtil.hashToken(activationToken);
        AccountActivationToken foundToken =  activationTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("El token proporcionado no es válido"));

        if (foundToken.isTokenExpired()){
            //remove token from db
            activationTokenRepository.delete(foundToken);
            throw new ExpiredTokenException("El token proporcionado ha expirado");
        }
        if (foundToken.isUsed()) {
            throw new IllegalArgumentException("El token proporcionado ya fue utilizado");
        }

        User user = foundToken.getUser();
        user.setActive(true);
        foundToken.setUsed(true);

        return  ApiResponse.builder()
                .message("La cuenta se ha activado")
                .status(true)
                .build();
    }

    @Transactional
    public void createPasswordResetToken(String email) {
        userRepository.findByEmail(email)
                .ifPresent(u -> {
                    passwordResetTokenRepository.deleteByUserId(u.getId());

                    String token = resetTokenService.createToken(u);

                    String resetLink = "%s/reset-token/%s".formatted(websiteUrl, token);

                    emailService.registerEmailData(u.getEmail(),
                            EmailType.PASSWORD_RESET,
                            Map.of("name", u.getFullName(),
                                    "resetLink", resetLink));

                });

    }

    @Transactional
    public void resetPassword(String resetToken, String newPassword) {
        String tokenHash = TokenGenerationUtil.hashToken(resetToken);
        PasswordResetToken foundResetToken =  passwordResetTokenRepository
                .findByTokenHash(tokenHash)
                .orElseThrow(() -> new IllegalArgumentException("El token proporcionado no es válido"));

        if (foundResetToken.isTokenExpired()){
            //remove token from db
            passwordResetTokenRepository.delete(foundResetToken);
            throw new ExpiredTokenException("El token proporcionado ha expirado");
        }

        User user = foundResetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        passwordResetTokenRepository.delete(foundResetToken);

    }

    @Transactional
    public ApiResponse requestActivationLink(String email) {
        User user =  userRepository.findByEmail(email)
                .orElseThrow(() -> new InvalidEmailException("El email no está asociado a una cuenta en el sistema"));
        activationTokenRepository.deleteByUserId(user.getId());
        activationTokenRepository.flush();
        String token = activationTokenService.createToken(user);
        emailService.registerEmailData(email, EmailType.ACCOUNT_ACTIVATION, Map.of(
                "name", user.getFullName(),
                "activationLink", websiteUrl + "/activate-user/" + token
        ));
        return ApiResponse.builder()
                .message("Se ha enviado un correo para realizar el proceso de activación")
                .status(true)
                .build();
    }

    @Override
    public void refreshToken(String token, HttpServletResponse response) {
        Claims claims = jwtUtil.parseToken(token);
        if (claims == null || jwtUtil.isExpired(claims)){
            throw new ExpiredTokenException("El token no es válido");
        }
        String email = claims.get("email", String.class);

        User user = userRepository.findByEmail(email).orElseThrow();

        String accessToken = jwtUtil.generateAccessToken(user);
        createAccessCookie(response, accessToken);
    }

}
