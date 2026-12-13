package com.bcet.club.service.impl;

import com.bcet.club.dto.ProposalRequestDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.repository.*;
import com.bcet.club.service.NotificationService;
import com.bcet.club.service.ProposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProposalServiceImpl implements ProposalService {

    private final ProposalRequestRepository proposalRepository;
    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final EventRepository eventRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public ProposalRequest submitEventRequest(Long studentId, ProposalRequestDto dto) {
        User requester = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!StringUtils.hasText(dto.getEventTitle())) {
            throw new BusinessException("Event name is required.");
        }
        if (dto.getDateFrom() == null || dto.getDateTo() == null) {
            throw new BusinessException("From date and To date are required.");
        }
        if (dto.getDateFrom().isBefore(LocalDate.now())) {
            throw new BusinessException("From date cannot be in the past.");
        }
        if (dto.getDateTo().isBefore(dto.getDateFrom())) {
            throw new BusinessException("To date must be the same as or after From date.");
        }
        if (dto.getStartTime() == null || dto.getEndTime() == null || !dto.getEndTime().isAfter(dto.getStartTime())) {
            throw new BusinessException("End time must be after Start time.");
        }
        if (!StringUtils.hasText(dto.getVenue())) {
            throw new BusinessException("Venue is required.");
        }
        if (dto.getMaxCapacity() == null || dto.getMaxCapacity() < 1) {
            throw new BusinessException("Maximum participants must be at least 1.");
        }

        Club club = null;
        if (dto.getClubId() != null) {
            club = clubRepository.findById(dto.getClubId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected club not found."));
        }

        ProposalRequest req = ProposalRequest.builder()
                .requester(requester)
                .type(ProposalType.EVENT_REQUEST)
                .status(ProposalStatus.PENDING)
                .club(club)
                .eventTitle(dto.getEventTitle().trim())
                .eventDescription(dto.getEventDescription() != null ? dto.getEventDescription().trim() : "")
                .dateFrom(dto.getDateFrom())
                .dateTo(dto.getDateTo())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .venue(dto.getVenue().trim())
                .maxCapacity(dto.getMaxCapacity())
                .build();

        return proposalRepository.save(req);
    }

    @Override
    @Transactional
    public ProposalRequest submitClubFormationRequest(Long studentId, ProposalRequestDto dto) {
        User requester = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (!StringUtils.hasText(dto.getClubName()) || !StringUtils.hasText(dto.getClubCode())) {
            throw new BusinessException("Club name and short code are required.");
        }
        if (!StringUtils.hasText(dto.getClubDescription())) {
            throw new BusinessException("Club description is required.");
        }
        String name = dto.getClubName().trim();
        String code = dto.getClubCode().trim().toUpperCase();
        if (clubRepository.existsByNameIgnoreCase(name)) {
            throw new DuplicateResourceException("A club with this name already exists.");
        }
        if (clubRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A club with this code already exists.");
        }

        ProposalRequest req = ProposalRequest.builder()
                .requester(requester)
                .type(ProposalType.CLUB_FORMATION)
                .status(ProposalStatus.PENDING)
                .clubName(name)
                .clubCode(code)
                .clubDescription(dto.getClubDescription().trim())
                .contactEmail(StringUtils.hasText(dto.getContactEmail()) ? dto.getContactEmail().trim().toLowerCase() : requester.getEmail())
                .build();

        return proposalRepository.save(req);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProposalRequest> getMyRequests(Long studentId) {
        return proposalRepository.findByRequesterIdOrderByCreatedAtDesc(studentId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProposalRequest> getAllRequestsForAdmin() {
        return proposalRepository.findAllByOrderByCreatedAtDesc();
    }

    @Override
    @Transactional
    public void approveRequest(Long requestId, String remarks) {
        ProposalRequest req = proposalRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found."));
        if (req.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessException("This request has already been reviewed.");
        }

        if (req.getType() == ProposalType.CLUB_FORMATION) {
            if (clubRepository.existsByNameIgnoreCase(req.getClubName())
                    || clubRepository.existsByCodeIgnoreCase(req.getClubCode())) {
                throw new DuplicateResourceException("A club with this name or code already exists.");
            }
            Club club = Club.builder()
                    .name(req.getClubName())
                    .code(req.getClubCode())
                    .description(req.getClubDescription())
                    .contactEmail(req.getContactEmail())
                    .active(true)
                    .build();
            Club savedClub = clubRepository.save(club);
            membershipRepository.save(ClubMembership.builder()
                    .user(req.getRequester())
                    .club(savedClub)
                    .position(ClubPosition.MEMBER)
                    .build());

            notificationService.notifyUser(
                    req.getRequester(),
                    "Your club formation request for \"" + savedClub.getName() + "\" has been approved!",
                    NotificationType.GENERAL);
        } else {
            Event event = Event.builder()
                    .title(req.getEventTitle())
                    .description(req.getEventDescription() != null ? req.getEventDescription() : "")
                    .club(req.getClub())
                    .category(EventCategory.OTHER)
                    .dateFrom(req.getDateFrom())
                    .dateTo(req.getDateTo())
                    .startTime(req.getStartTime())
                    .endTime(req.getEndTime())
                    .venue(req.getVenue())
                    .maxCapacity(req.getMaxCapacity())
                    .registrationDeadline(LocalDateTime.of(req.getDateFrom(), req.getStartTime()))
                    .status(EventStatus.UPCOMING)
                    .certificateEnabled(true)
                    .autoApprove(true)
                    .qrCheckInToken(UUID.randomUUID().toString().replace("-", "").substring(0, 16))
                    .createdBy(req.getRequester())
                    .build();
            eventRepository.save(event);

            notificationService.notifyUser(
                    req.getRequester(),
                    "Your event request \"" + event.getTitle() + "\" has been approved and is now live for students!",
                    NotificationType.GENERAL);
        }

        req.setStatus(ProposalStatus.APPROVED);
        req.setAdminRemarks(StringUtils.hasText(remarks) ? remarks.trim() : "Approved");
        req.setReviewedAt(LocalDateTime.now());
        proposalRepository.save(req);
    }

    @Override
    @Transactional
    public void rejectRequest(Long requestId, String remarks) {
        ProposalRequest req = proposalRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Request not found."));
        if (req.getStatus() != ProposalStatus.PENDING) {
            throw new BusinessException("This request has already been reviewed.");
        }
        req.setStatus(ProposalStatus.REJECTED);
        req.setAdminRemarks(StringUtils.hasText(remarks) ? remarks.trim() : "Rejected by Admin");
        req.setReviewedAt(LocalDateTime.now());
        proposalRepository.save(req);

        String label = req.getType() == ProposalType.CLUB_FORMATION ? req.getClubName() : req.getEventTitle();
        notificationService.notifyUser(
                req.getRequester(),
                "Your request for \"" + label + "\" was not approved. Remarks: " + req.getAdminRemarks(),
                NotificationType.GENERAL);
    }
}
