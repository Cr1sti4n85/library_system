package com.soracel.library_system.payload.dto;

import com.soracel.library_system.domain.SubscriptionStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@Builder
public class SubscriptionDTO {

    private Long id;

    private Long userId;

    private String userName;

    @Email(message = "El correo no tiene formato correcto")
    private String email;

    @NotNull(message = "La id del plan es obligatoria")
    private Long planId;

    private String planName;
    private String planCode;
    private BigDecimal price;
    private String currency;
    private LocalDateTime  startDate;
    private LocalDateTime endDate;
    private String planDescription;
    private SubscriptionStatus status;
    private Boolean isActive;
    private Integer maxBooksAllowed;
    private Integer maxDaysPerBook;
    private Boolean autoRenew;
    private LocalDateTime cancelledAt;
    private String cancellationReason;
    private String notes;
    private Long daysRemaining;
    private Boolean isValid;
    private Boolean isExpired;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
