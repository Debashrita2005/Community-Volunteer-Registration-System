package com.bcet.club.repository;

import com.bcet.club.entity.ProposalRequest;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProposalRequestRepository extends JpaRepository<ProposalRequest, Long> {

    @EntityGraph(attributePaths = {"requester", "club"})
    List<ProposalRequest> findByRequesterIdOrderByCreatedAtDesc(Long requesterId);

    @EntityGraph(attributePaths = {"requester", "club"})
    List<ProposalRequest> findAllByOrderByCreatedAtDesc();
}
