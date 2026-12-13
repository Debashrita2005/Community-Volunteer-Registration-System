package com.bcet.club.service.impl;

import com.bcet.club.dto.*;
import com.bcet.club.entity.Department;
import com.bcet.club.entity.PasswordResetToken;
import com.bcet.club.entity.Role;
import com.bcet.club.entity.User;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.repository.PasswordResetTokenRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of UserService managing BCET student registration, profiles, and password resets.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository resetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${app.registration.allowed-email-domain:}")
    private String allowedEmailDomain;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${spring.mail.username:noreply@bcetdgp.ac.in}")
    private String mailFrom;

    @Override
    @Transactional
    public User registerStudent(StudentRegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        String normalizedRoll = request.getRollNumber().trim().toUpperCase();

        if (StringUtils.hasText(allowedEmailDomain)) {
            String domain = allowedEmailDomain.trim().toLowerCase();
            if (!normalizedEmail.endsWith("@" + domain)) {
                throw new BusinessException("Registration is restricted to @" + domain + " email addresses.");
            }
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }
        if (userRepository.existsByRollNumber(normalizedRoll)) {
            throw new DuplicateResourceException("An account with this BCET roll number already exists.");
        }
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("Password and confirm password do not match.");
        }

        boolean isAdmin = "ADMIN".equalsIgnoreCase(request.getAccountType());
        if (!isAdmin && request.getDepartment() == null) {
            throw new BusinessException("Department is required for student registration.");
        }
        if (!isAdmin && request.getYear() == null) {
            throw new BusinessException("Academic year is required for student registration.");
        }

        User user = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .rollNumber(normalizedRoll)
                .department(request.getDepartment() != null ? request.getDepartment() : Department.OTHER)
                .year(isAdmin ? null : request.getYear())
                .section(!isAdmin && StringUtils.hasText(request.getSection()) ? request.getSection().trim().toUpperCase() : null)
                .age(request.getAge())
                .address(StringUtils.hasText(request.getAddress()) ? request.getAddress().trim() : null)
                .skills(StringUtils.hasText(request.getSkills()) ? request.getSkills().trim() : null)
                .interests(StringUtils.hasText(request.getInterests()) ? request.getInterests().trim() : null)
                .availability(StringUtils.hasText(request.getAvailability()) ? request.getAvailability().trim() : null)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(isAdmin ? Role.SUPER_ADMIN : Role.STUDENT)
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
    @Transactional
    public User updateProfile(Long userId, UserProfileDto dto) {
        User user = findById(userId);
        user.setName(dto.getName().trim());
        user.setPhone(dto.getPhone().trim());
        if (dto.getDepartment() != null) {
            user.setDepartment(dto.getDepartment());
        }
        if (dto.getYear() != null) {
            user.setYear(dto.getYear());
        }
        if (dto.getSection() != null) {
            user.setSection(StringUtils.hasText(dto.getSection()) ? dto.getSection().trim().toUpperCase() : null);
        }
        if (dto.getEmployeeId() != null) {
            user.setEmployeeId(StringUtils.hasText(dto.getEmployeeId()) ? dto.getEmployeeId().trim().toUpperCase() : null);
        }
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User save(User user) {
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

    @Override
    @Transactional
    public String createPasswordResetToken(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase();
        var userOpt = userRepository.findByEmail(normalized);
        if (userOpt.isEmpty() || !userOpt.get().isActive()) {
            return null;
        }
        User user = userOpt.get();
        String token = UUID.randomUUID().toString();
        PasswordResetToken resetToken = PasswordResetToken.builder()
                .token(token)
                .user(user)
                .expiresAt(LocalDateTime.now().plusMinutes(30))
                .used(false)
                .build();
        resetTokenRepository.save(resetToken);

        String resetLink = baseUrl + "/reset-password?token=" + token;
        sendResetEmail(user.getEmail(), resetLink);
        return token;
    }

    @Override
    @Transactional(readOnly = true)
    public void validatePasswordResetToken(String token) {
        PasswordResetToken resetToken = resetTokenRepository.findByToken(token)
                .orElseThrow(() -> new BusinessException("Invalid password reset token."));
        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BusinessException("This password reset link has expired or has already been used.");
        }
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BusinessException("New password and confirmation do not match.");
        }
        PasswordResetToken resetToken = resetTokenRepository.findByToken(request.getToken())
                .orElseThrow(() -> new BusinessException("Invalid password reset token."));
        if (resetToken.isUsed() || resetToken.isExpired()) {
            throw new BusinessException("This password reset link has expired or has already been used.");
        }

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        resetToken.setUsed(true);
        resetTokenRepository.save(resetToken);
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> getAllStudents() {
        return userRepository.findByRoleOrderByNameAsc(Role.STUDENT);
    }

    @Override
    @Transactional
    public User toggleUserActive(Long targetUserId, Long actorUserId) {
        if (targetUserId.equals(actorUserId)) {
            throw new BusinessException("You cannot deactivate your own active account.");
        }
        User target = findById(targetUserId);
        if (target.getRole() == Role.SUPER_ADMIN) {
            throw new BusinessException("Super Admin accounts cannot be deactivated here.");
        }
        target.setActive(!target.isActive());
        return userRepository.save(target);
    }

    private void sendResetEmail(String to, String resetLink) {
        if (!mailEnabled) {
            log.info("Mail disabled; password reset link for {}: {}", to, resetLink);
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (sender == null) {
            log.warn("MailSender unavailable; could not send reset email to {}", to);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailFrom);
            msg.setTo(to);
            msg.setSubject("BCET Club Portal - Password Reset");
            msg.setText("Click the link below to reset your password (valid for 30 minutes):\n" + resetLink);
            sender.send(msg);
        } catch (Exception ex) {
            log.warn("Failed to send password reset email to {}: {}", to, ex.getMessage());
        }
    }
}
