package com.community.volunteer.service.impl;

import com.community.volunteer.dto.ChangePasswordRequest;
import com.community.volunteer.dto.RegisterRequest;
import com.community.volunteer.dto.UserProfileDto;
import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implementation of UserService handling registration, profile updates, and password changes.
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public User registerVolunteer(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("Password and confirm password do not match.");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .address(request.getAddress().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.VOLUNTEER)
                .active(true)
                .build();

        return userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public User findByEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        return userRepository.findByEmail(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + normalized));
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> findActiveCoordinators() {
        return userRepository.findByRoleAndActiveTrueOrderByNameAsc(Role.COORDINATOR);
    }

    @Override
    @Transactional
    public User updateProfile(Long userId, UserProfileDto dto) {
        User user = findById(userId);
        user.setName(dto.getName().trim());
        user.setPhone(dto.getPhone().trim());
        user.setAddress(dto.getAddress().trim());
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findById(userId);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new BusinessException("Current password is incorrect.");
        }

        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new BusinessException("New password and confirmation do not match.");
        }

        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }
}
