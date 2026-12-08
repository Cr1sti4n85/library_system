package com.soracel.library_system.service;

import com.soracel.library_system.model.User;

public interface ActivationTokenService {
    String createToken(User user);
}
