package com.soracel.library_system.controller;

import com.soracel.library_system.common.cookies.CookieGenerator;
import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.request.ActivationRequest;
import com.soracel.library_system.payload.request.ForgotPasswordRequest;
import com.soracel.library_system.payload.request.LoginRequest;
import com.soracel.library_system.payload.request.ResetPasswordRequest;
import com.soracel.library_system.payload.response.ApiResponse;
import com.soracel.library_system.payload.response.AuthResponse;
import com.soracel.library_system.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody UserDTO userDto){
        AuthResponse authResponse = authService.signup(userDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse);
    }

    @PutMapping("/account/{token}")
    public ResponseEntity<ApiResponse> activateAccount(@PathVariable String token){
        ApiResponse resp = authService.activateAccount(token);
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/account")
    public ResponseEntity<ApiResponse> requestActivation(@Valid @RequestBody ActivationRequest request){
        ApiResponse resp = authService.requestActivationLink(request.getEmail());
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/login")
    public ResponseEntity<UserDTO> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response){
        UserDTO loggedInUser = authService.login(request.getEmail(), request.getPassword(), response);
        return ResponseEntity.status(HttpStatus.CREATED).body(loggedInUser);
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request){
        authService.createPasswordResetToken(request.getEmail());

        ApiResponse resp = ApiResponse.builder()
                .message("Se ha enviado un link a tu dirección de correo para restablecer la contraseña")
                .status(true)
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse> resetPassword(@Valid @RequestBody ResetPasswordRequest request){
        authService.resetPassword(request.getResetToken(), request.getPassword());
        ApiResponse resp = ApiResponse.builder()
                .message("Se ha restablecido su contraseña")
                .status(true)
                .build();
        return ResponseEntity.status(HttpStatus.OK).body(resp);
    }

    @PostMapping("/refresh")
    public ResponseEntity<Void> refresh(
            @CookieValue("refresh-token") String refreshToken, HttpServletResponse response){

        authService.refreshToken(refreshToken, response);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout() {
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE,
                        CookieGenerator.createExpiredCookie("access-token", "/"))
                .header(HttpHeaders.SET_COOKIE,
                        CookieGenerator.createExpiredCookie("refresh-token", "/api/auth/refresh"))
                .build();
    }
}
