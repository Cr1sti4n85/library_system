package com.soracel.library_system.payload.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ActivationRequest {

    @Email(message = "El formato no es válido")
    @NotNull(message = "el correo electrónico es obligatorio")
    private String email;
}
