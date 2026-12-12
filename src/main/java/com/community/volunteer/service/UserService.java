package com.community.volunteer.service;

import com.community.volunteer.dto.ChangePasswordRequest;
import com.community.volunteer.dto.RegisterRequest;
import com.community.volunteer.dto.UserProfileDto;
import com.community.volunteer.entity.User;

import java.util.List;

/**
 * Service interface for user registration, profile management, and password changes.
 */
public interface UserService {

    User registerVolunteer(RegisterRequest request);

    User findById(Long id);

    User findByEmail(String email);

    List<User> findActiveCoordinators();

    User updateProfile(Long userId, UserProfileDto dto);

    void changePassword(Long userId, ChangePasswordRequest request);
}
