package com.soracel.library_system.payload.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResetPasswordRequest {
    @NotBlank(message = "El campo no puede estar vacío")
    @NotNull(message = "El token es obligatorio")
    private String resetToken;
    @NotBlank(message = "El campo no puede estar vacío")
    @NotNull(message = "La contraseña es obligatoria")
    @Pattern(
            regexp = "^(?=.*\\d)(?=.*\\p{Lu})(?=.*[^\\p{L}\\p{N}\\s]).{10,20}$",
            message = "La contraseña debe tener entre 10 y 20 caracteres, con al menos un número, " +
                    "una mayúscula y un carácter especial"
    )
    private String password;
}
