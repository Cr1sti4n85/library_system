package com.soracel.library_system.service.impl;

import com.soracel.library_system.model.PasswordResetToken;
import com.soracel.library_system.model.User;
import com.soracel.library_system.repository.PasswordResetTokenRepository;
import com.soracel.library_system.service.ResetTokenService;
import com.soracel.library_system.utils.TokenGenerationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ResetTokenServiceImpl implements ResetTokenService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;

    @Override
    public String createToken(User user) {
        String temporaryToken = TokenGenerationUtil.generateRawToken();
        String tokenHash = TokenGenerationUtil.hashToken(temporaryToken);

        PasswordResetToken resetToken = PasswordResetToken.builder()
                .tokenHash(tokenHash)
                .user(user)
                .build();
        passwordResetTokenRepository.save(resetToken);
        return temporaryToken;
    }
}
