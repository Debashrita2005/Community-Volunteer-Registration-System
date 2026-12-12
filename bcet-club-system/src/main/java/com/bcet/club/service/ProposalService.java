package com.bcet.club.service;

import com.bcet.club.dto.ProposalRequestDto;
import com.bcet.club.entity.ProposalRequest;

import java.util.List;

public interface ProposalService {

    ProposalRequest submitEventRequest(Long studentId, ProposalRequestDto dto);

    ProposalRequest submitClubFormationRequest(Long studentId, ProposalRequestDto dto);

    List<ProposalRequest> getMyRequests(Long studentId);

    List<ProposalRequest> getAllRequestsForAdmin();

    void approveRequest(Long requestId, String remarks);

    void rejectRequest(Long requestId, String remarks);
}
