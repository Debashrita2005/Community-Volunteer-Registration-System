package com.bcet.club.repository;

import com.bcet.club.entity.Club;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClubRepository extends JpaRepository<Club, Long> {

    Optional<Club> findByNameIgnoreCase(String name);

    Optional<Club> findByCodeIgnoreCase(String code);

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    List<Club> findByActiveTrueOrderByNameAsc();

    List<Club> findAllByOrderByNameAsc();

    long countByActiveTrue();
}
