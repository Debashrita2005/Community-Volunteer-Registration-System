package com.bcet.club.service;

import com.bcet.club.dto.ClubFormDto;
import com.bcet.club.dto.ClubSummaryDto;
import com.bcet.club.entity.Club;
import com.bcet.club.entity.ClubMembership;
import com.bcet.club.entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Service interface for managing BCET clubs and Club Head assignments.
 */
public interface ClubService {

    List<ClubSummaryDto> getAllClubs();

    List<ClubSummaryDto> getActiveClubs();

    Club getClubById(Long id);

    ClubSummaryDto getClubSummary(Long id);

    ClubFormDto getClubForm(Long id);

    Club createClub(ClubFormDto dto, MultipartFile logoFile);

    Club updateClub(Long id, ClubFormDto dto, MultipartFile logoFile);

    void toggleClubActive(Long id);

    List<ClubMembership> getClubHeads(Long clubId);

    List<Club> getClubsManagedBy(Long userId);

    List<User> listEligibleClubHeadCandidates();

    void assignClubHead(Long clubId, Long userId);

    void removeClubHead(Long clubId, Long userId);
}
