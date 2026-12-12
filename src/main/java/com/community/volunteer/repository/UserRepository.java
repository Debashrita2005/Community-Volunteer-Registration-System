package com.community.volunteer.repository;

import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    List<User> findByRoleOrderByNameAsc(Role role);

    List<User> findByRoleAndActiveTrueOrderByNameAsc(Role role);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
