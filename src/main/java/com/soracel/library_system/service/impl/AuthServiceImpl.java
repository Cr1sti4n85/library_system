package com.soracel.library_system.service.impl;

import com.soracel.library_system.configurations.JwtUtil;
import com.soracel.library_system.exception.ExpiredTokenException;
import com.soracel.library_system.exception.InvalidCredentialsException;
import com.soracel.library_system.exception.InvalidEmailException;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.mapper.UserMapper;
import com.soracel.library_system.model.PasswordResetToken;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.response.AuthResponse;
import com.soracel.library_system.repository.PasswordResetTokenRepository;
import com.soracel.library_system.repository.UserRepository;
import com.soracel.library_system.service.AuthService;
import com.soracel.library_system.service.EmailService;
import com.soracel.library_system.utils.PasswordResetTokenUtil;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil  jwtUtil;
    private final CustomUserServiceImpl customUserService;
    private final PasswordResetTokenRepository  passwordResetTokenRepository;
    private final EmailService emailService;
    @Value("${websiteUrl}")
    private String websiteUrl;

    @Override
    public AuthResponse signup(UserDTO request) {
        Optional<User> user = userRepository
                .findByEmail(request.getEmail());

        if  (user.isPresent()) {
            throw  new InvalidEmailException("Email ya existe");
        }
        request.setPassword(passwordEncoder.encode(request.getPassword()));
        request.setLastLogin(LocalDateTime.now());

        User newUser = UserMapper.toEntity(request);
        userRepository.save(newUser);
        return  AuthResponse.builder()
                .message("Registro correcto")
                .title("Bienvenido")
                .user(UserMapper.toDTO(newUser))
                .build();
    }

    public AuthResponse login(String username, String password) {
        Authentication authentication = authenticate(username, password);
        SecurityContextHolder.getContext().setAuthentication(authentication);
        String token = jwtUtil.generateToken(authentication);

        User user = userRepository
                .findByEmail(username)
                .orElseThrow(() -> new InvalidEmailException("Email inválido"));

        //update last login
        user.setLastLogin(LocalDateTime.now());
        userRepository.save(user);

        return AuthResponse.builder()
                .title("Inicio de sesión exitoso")
                .message("Bienvenido" + username)
                .jwt(token)
                .user(UserMapper.toDTO(user))
                .build();
    }

    private Authentication authenticate(String username, String password) {
        UserDetails userDetails = customUserService.loadUserByUsername(username);

        if (!passwordEncoder.matches(password, userDetails.getPassword())) {
            throw new InvalidCredentialsException("Las credenciales de acceso no son válidas");
        }

        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Transactional
    public void createPasswordResetToken(String email) {
        userRepository.findByEmail(email)
                .ifPresent(u -> {
                    passwordResetTokenRepository.deleteByUserId(u.getId());
                    String temporaryToken = PasswordResetTokenUtil.generateRawToken();
                    String tokenHash = PasswordResetTokenUtil.hashToken(temporaryToken);

                    PasswordResetToken resetToken = PasswordResetToken.builder()
                            .tokenHash(tokenHash)
                            .user(u)
                            .expiryDate(LocalDateTime.now().plusMinutes(10))
                            .build();
                    passwordResetTokenRepository.save(resetToken);
                    String resetLink = "%s/reset-token/%s".formatted(websiteUrl, temporaryToken);
                    String subject = "Restablecimiento de contraseña";

                    String template = "email/reset-pass-notification";
                    Map<String, Object> data = new HashMap<>();
                    data.put("name", u.getFullName());
                    data. put("resetLink", resetLink);
                    data.put("year", LocalDateTime.now().getYear());

                    emailService.sendEmailWithTemplate(email, subject, template, data);
                });

    }

    @Transactional
    public void resetPassword(String resetToken, String newPassword) {
        String tokenHash = PasswordResetTokenUtil.hashToken(resetToken);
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
}
