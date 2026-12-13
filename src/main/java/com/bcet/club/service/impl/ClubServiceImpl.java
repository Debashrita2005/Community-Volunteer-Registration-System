package com.bcet.club.service.impl;

import com.bcet.club.dto.ClubFormDto;
import com.bcet.club.dto.ClubSummaryDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.repository.ClubMembershipRepository;
import com.bcet.club.repository.ClubRepository;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.ClubService;
import com.bcet.club.util.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Implementation of ClubService handling club CRUD, logo uploads, deactivation, and Club Head assignments.
 */
@Service
@RequiredArgsConstructor
public class ClubServiceImpl implements ClubService {

    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;
    private final FileStorageService fileStorageService;

    @Override
    @Transactional(readOnly = true)
    public List<ClubSummaryDto> getAllClubs() {
        Map<Long, Long> eventCounts = loadActiveEventCounts();
        return clubRepository.findAllByOrderByNameAsc().stream()
                .map(c -> toSummary(c, eventCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClubSummaryDto> getActiveClubs() {
        Map<Long, Long> eventCounts = loadActiveEventCounts();
        return clubRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(c -> toSummary(c, eventCounts.getOrDefault(c.getId(), 0L)))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Club getClubById(Long id) {
        return clubRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Club not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public ClubSummaryDto getClubSummary(Long id) {
        Club club = getClubById(id);
        long count = loadActiveEventCounts().getOrDefault(club.getId(), 0L);
        return toSummary(club, count);
    }

    @Override
    @Transactional(readOnly = true)
    public ClubFormDto getClubForm(Long id) {
        Club club = getClubById(id);
        ClubFormDto dto = new ClubFormDto();
        dto.setId(club.getId());
        dto.setName(club.getName());
        dto.setCode(club.getCode());
        dto.setDescription(club.getDescription());
        dto.setContactEmail(club.getContactEmail());
        dto.setExistingLogoPath(club.getLogoPath());
        dto.setActive(club.isActive());
        return dto;
    }

    @Override
    @Transactional
    public Club createClub(ClubFormDto dto, MultipartFile logoFile) {
        String name = dto.getName().trim();
        String code = dto.getCode().trim().toUpperCase();

        if (clubRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A club with this name already exists.");
        }
        if (clubRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A club with this code already exists.");
        }

        String logoPath = fileStorageService.storeImage(logoFile, "clubs");

        Club club = Club.builder()
                .name(name)
                .code(code)
                .description(dto.getDescription().trim())
                .contactEmail(dto.getContactEmail() != null ? dto.getContactEmail().trim().toLowerCase() : null)
                .logoPath(logoPath)
                .active(dto.isActive())
                .build();

        return clubRepository.save(club);
    }

    @Override
    @Transactional
    public Club updateClub(Long id, ClubFormDto dto, MultipartFile logoFile) {
        Club club = getClubById(id);
        String name = dto.getName().trim();
        String code = dto.getCode().trim().toUpperCase();

        clubRepository.findByNameIgnoreCase(name)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Another club with this name already exists.");
                });

        clubRepository.findByCodeIgnoreCase(code)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Another club with this code already exists.");
                });

        String uploadedLogo = fileStorageService.storeImage(logoFile, "clubs");
        if (uploadedLogo != null) {
            club.setLogoPath(uploadedLogo);
        }

        club.setName(name);
        club.setCode(code);
        club.setDescription(dto.getDescription().trim());
        club.setContactEmail(dto.getContactEmail() != null ? dto.getContactEmail().trim().toLowerCase() : null);
        club.setActive(dto.isActive());

        return clubRepository.save(club);
    }

    @Override
    @Transactional
    public void toggleClubActive(Long id) {
        Club club = getClubById(id);
        club.setActive(!club.isActive());
        clubRepository.save(club);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClubMembership> getClubHeads(Long clubId) {
        return membershipRepository.findByClubIdAndPosition(clubId, ClubPosition.CLUB_HEAD);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Club> getClubsManagedBy(Long userId) {
        return membershipRepository.findByUserIdAndPosition(userId, ClubPosition.CLUB_HEAD)
                .stream()
                .map(ClubMembership::getClub)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listEligibleClubHeadCandidates() {
        List<User> candidates = new ArrayList<>();
        candidates.addAll(userRepository.findByRoleOrderByNameAsc(Role.STUDENT));
        candidates.addAll(userRepository.findByRoleOrderByNameAsc(Role.CLUB_HEAD));
        return candidates.stream().filter(User::isActive).toList();
    }

    @Override
    @Transactional
    public void assignClubHead(Long clubId, Long userId) {
        Club club = getClubById(clubId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (!user.isActive()) {
            throw new BusinessException("Inactive users cannot be assigned as Club Head.");
        }
        if (user.getRole() == Role.SUPER_ADMIN) {
            throw new BusinessException("Super Admin cannot be assigned as a Club Head.");
        }

        ClubMembership membership = membershipRepository.findByUserIdAndClubId(userId, clubId)
                .orElseGet(() -> ClubMembership.builder().user(user).club(club).build());
        membership.setPosition(ClubPosition.CLUB_HEAD);
        membershipRepository.save(membership);

        if (user.getRole() != Role.CLUB_HEAD) {
            user.setRole(Role.CLUB_HEAD);
            userRepository.save(user);
        }
    }

    @Override
    @Transactional
    public void removeClubHead(Long clubId, Long userId) {
        ClubMembership membership = membershipRepository.findByUserIdAndClubId(userId, clubId)
                .orElseThrow(() -> new ResourceNotFoundException("Club membership not found."));

        membership.setPosition(ClubPosition.MEMBER);
        membershipRepository.save(membership);

        User user = membership.getUser();
        if (user.getRole() == Role.CLUB_HEAD
                && !membershipRepository.existsByUserIdAndPosition(userId, ClubPosition.CLUB_HEAD)) {
            user.setRole(Role.STUDENT);
            userRepository.save(user);
        }
    }

    private Map<Long, Long> loadActiveEventCounts() {
        return eventRepository.countActiveEventsByClub(EventStatus.CANCELLED).stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> (Long) row[1]));
    }

    private ClubSummaryDto toSummary(Club club, long eventCount) {
        List<String> headNames = membershipRepository.findByClubIdAndPosition(club.getId(), ClubPosition.CLUB_HEAD)
                .stream()
                .map(m -> m.getUser().getName())
                .toList();
        return ClubSummaryDto.from(club, headNames, eventCount);
    }
}
