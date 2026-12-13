package com.soracel.library_system.payload.dto;

import com.soracel.library_system.domain.AuthProvider;
import com.soracel.library_system.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserDTO {
    private Long id;
    @NotNull(message = "El email es obligatorio")
    @Email(message = "El correo no tiene formato correcto")
    private String email;
    @NotNull(message = "La contraseña es obligatoria")
    private String password;
    private String phone;
    @NotNull(message = "El nombre es obligatorio")
    private String fullName;
    private UserRole role;
    private String username;
    private AuthProvider authProvider;
    private Boolean isActive;
    private LocalDateTime lastLogin;
}
