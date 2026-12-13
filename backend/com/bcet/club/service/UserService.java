package com.bcet.club.service;

import com.bcet.club.dto.*;
import com.bcet.club.entity.User;

import java.util.List;

/**
 * Service interface for student registration, authentication support, profile edits, and password resets.
 */
public interface UserService {

    User registerStudent(StudentRegisterRequest request);

    User findById(Long id);

    User findByEmail(String email);

    List<User> getAllStudents();

    User toggleUserActive(Long targetUserId, Long actorUserId);

    User updateProfile(Long userId, UserProfileDto dto);

    User save(User user);

    void changePassword(Long userId, ChangePasswordRequest request);

    String createPasswordResetToken(String email);

    void validatePasswordResetToken(String token);

    void resetPassword(ResetPasswordRequest request);
}
