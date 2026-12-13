package com.bcet.club.repository;

import com.bcet.club.entity.ClubMembership;
import com.bcet.club.entity.ClubPosition;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ClubMembershipRepository extends JpaRepository<ClubMembership, Long> {

    @EntityGraph(attributePaths = {"user", "club"})
    List<ClubMembership> findByUserIdAndPosition(Long userId, ClubPosition position);

    @EntityGraph(attributePaths = {"user", "club"})
    List<ClubMembership> findByClubIdAndPosition(Long clubId, ClubPosition position);

    Optional<ClubMembership> findByUserIdAndClubId(Long userId, Long clubId);

    boolean existsByUserIdAndClubIdAndPosition(Long userId, Long clubId, ClubPosition position);

    boolean existsByUserIdAndPosition(Long userId, ClubPosition position);
}
