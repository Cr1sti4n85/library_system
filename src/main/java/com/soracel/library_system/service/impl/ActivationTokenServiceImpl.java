package com.soracel.library_system.service.impl;

import com.soracel.library_system.model.AccountActivationToken;
import com.soracel.library_system.model.User;
import com.soracel.library_system.repository.AccountActivationTokenRepository;
import com.soracel.library_system.repository.UserRepository;
import com.soracel.library_system.service.ActivationTokenService;
import com.soracel.library_system.utils.TokenGenerationUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActivationTokenServiceImpl implements ActivationTokenService {

    private final AccountActivationTokenRepository activationTokenRepository;
    private final UserRepository userRepository;

    @Override
    public String createToken(User user) {
        String temporaryToken = TokenGenerationUtil.generateRawToken();
        String tokenHash = TokenGenerationUtil.hashToken(temporaryToken);

        AccountActivationToken activationToken = AccountActivationToken
                .builder()
                .tokenHash(tokenHash)
                .user(user)
                .build();
        activationTokenRepository.save(activationToken);
        return temporaryToken;
    }
}
