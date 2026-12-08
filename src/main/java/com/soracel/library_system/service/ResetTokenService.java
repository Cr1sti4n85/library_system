package com.soracel.library_system.service;

import com.soracel.library_system.model.PasswordResetToken;
import com.soracel.library_system.model.User;


public interface ResetTokenService {
    String createToken(User user);
}
