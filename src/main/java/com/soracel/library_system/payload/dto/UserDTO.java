package com.soracel.library_system.payload.dto;

import com.soracel.library_system.domain.AuthProvider;
import com.soracel.library_system.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
    @Pattern(
            regexp = "^(?=.*\\d)(?=.*\\p{Lu})(?=.*[^\\p{L}\\p{N}\\s]).{10,20}$",
            message = "La contraseña debe tener entre 10 y 20 caracteres, con al menos un número, " +
                    "una mayúscula y un carácter especial"
    )
    private String password;
    private String phone;
    @NotNull(message = "El nombre es obligatorio")
    @Size(min = 2, message = "El nombre debe tener al menos dos caracteres de longitud")
    private String fullName;
    private UserRole role;
    private String username;
    private AuthProvider authProvider;
    private String profileImage;
    private Boolean isActive;
    private LocalDateTime lastLogin;
}
