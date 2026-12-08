package com.soracel.library_system.service;

import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.response.ApiResponse;
import com.soracel.library_system.payload.response.AuthResponse;
import jakarta.servlet.http.HttpServletResponse;

public interface AuthService {
    AuthResponse login(String username, String password, HttpServletResponse response);
    AuthResponse signup(UserDTO request);

    ApiResponse activateAccount(String token);

    void createPasswordResetToken(String email);

    void resetPassword(String token, String newPassword);

    ApiResponse requestActivationLink(String email);

    void refreshToken(String token, HttpServletResponse response);
}
