package com.bcet.club.controller;

import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.entity.EventStatus;
import com.bcet.club.entity.Role;
import com.bcet.club.repository.CertificateRepository;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.RegistrationRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.ClubService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

/**
 * Handles BCET portal landing page showcasing registered campus clubs
 * and any admin-approved independent campus events.
 */
@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ClubService clubService;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final UserRepository userRepository;
    private final CertificateRepository certificateRepository;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("clubs", clubService.getActiveClubs());
        model.addAttribute("totalVolunteers", userRepository.countByRole(Role.STUDENT));
        model.addAttribute("totalDrivesCompleted", eventRepository.countByStatus(EventStatus.COMPLETED));
        model.addAttribute("totalCertificates", certificateRepository.count());
        model.addAttribute("totalHours", certificateRepository.count() * 4L);
        List<EventSummaryDto> independentEvents = eventRepository
                .findByClubIsNullAndStatusNotOrderByDateFromAscStartTimeAsc(EventStatus.CANCELLED)
                .stream()
                .map(ev -> EventSummaryDto.from(
                        ev,
                        registrationRepository.countByEventIdAndStatusIn(
                                ev.getId(),
                                List.of(com.bcet.club.entity.RegistrationStatus.PENDING,
                                        com.bcet.club.entity.RegistrationStatus.APPROVED)),
                        false))
                .toList();
        model.addAttribute("independentEvents", independentEvents);
        return "home";
    }
}
