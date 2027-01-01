package com.soracel.library_system.service.impl;

import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.mapper.UserMapper;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payload.dto.UserDTO;
import com.soracel.library_system.payload.request.UpdateProfileRequest;
import com.soracel.library_system.repository.UserRepository;
import com.soracel.library_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    @Override
    public UserDTO getCurrentUser() {
        String email = getEmailFromAuth();
        User user = userRepository
                .findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuario no existe"));
        return UserMapper.toDTO(user);

    }

    @Override
    public User getCurrentUserEntity() {
        String email = getEmailFromAuth();
        return userRepository
                .findByEmail(email)
                .orElseThrow(() -> new NotFoundException("Usuario no existe"));
    }


    @Override
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Usuario no existe"));
    }

    @Override
    public void updateUserCustomerId(Long id, String customerId) {
        User user = userRepository.findById(id).orElseThrow(() -> new NotFoundException("Usuario no existe"));
        user.setCustomerId(customerId);
        userRepository.save(user);
    }

    @Override
    public User findByCustomerId(String customerId) {
        return userRepository
                .findByCustomerId(customerId)
                .orElse(null);
    }

    @Override
    public UserDTO updateProfile(UpdateProfileRequest request) {
        User user = getCurrentUserEntity();
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setFullName(request.getFullName());
        user.setProfileImage(request.getProfileImage());
        return  UserMapper.toDTO(userRepository.save(user));
    }


    @Override
    public List<UserDTO> getAllUsers() {
        List<User> users = userRepository.findAll();

        return UserMapper.toDTOList(users);
    }

    @Override
    public String getEmailFromAuth() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication instanceof AnonymousAuthenticationToken) {
            throw new BadCredentialsException("Usuario no autenticado");
        }
        return authentication.getName();

    }

}
