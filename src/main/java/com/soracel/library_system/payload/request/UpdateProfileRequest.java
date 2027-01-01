package com.soracel.library_system.payload.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProfileRequest {
    @NotNull(message = "El email es obligatorio")
    @Email(message = "El correo no tiene formato correcto")
    private String email;

    private String phone;

    @NotNull(message = "El nombre es obligatorio")
    @Size(min = 2, message = "El nombre debe tener al menos dos caracteres de longitud")
    private String fullName;

    private String profileImage;
}
