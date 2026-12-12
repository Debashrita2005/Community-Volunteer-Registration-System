package com.bcet.club.repository;

import com.bcet.club.entity.Role;
import com.bcet.club.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByRollNumber(String rollNumber);

    List<User> findByRoleOrderByNameAsc(Role role);

    long countByRole(Role role);

    long countByRoleAndActiveTrue(Role role);
}
