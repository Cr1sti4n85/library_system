package com.soracel.library_system.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "reset_tokens",
        indexes = {@Index(name = "idx_token_hash", columnList = "tokenHash", unique = true)})
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime expiryDate = LocalDateTime.now().plusMinutes(10);

    public Boolean isTokenExpired() {
        return expiryDate.isBefore(LocalDateTime.now());
    }
}
