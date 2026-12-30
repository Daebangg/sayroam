package com.daebangg.sayroam.recruitment.presentation.controller;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.presentation.api.RecruitmentApi;
import com.daebangg.sayroam.recruitment.presentation.dto.ConfirmRecruitmentResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.FindRecruitmentsRequest;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentDetailResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentListResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentMemberListResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentProfileResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.SaveRecruitmentRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/api/recruitments", produces = MediaType.APPLICATION_JSON_VALUE)
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RecruitmentController implements RecruitmentApi {
    private final RecruitmentService recruitmentService;

    // 모집글 관리
    @Override
    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RecruitmentDetailResponse> create(@AuthenticationPrincipal AuthenticatedAccount account,
                                                            @Valid @RequestBody SaveRecruitmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(RecruitmentDetailResponse.from(
                recruitmentService.create(account.userId(), request.toCommand())));
    }

    @Override
    @PutMapping(value = "/{recruitmentId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RecruitmentDetailResponse> update(@AuthenticationPrincipal AuthenticatedAccount account,
                                                            @PathVariable long recruitmentId,
                                                            @Valid @RequestBody SaveRecruitmentRequest request) {
        return ResponseEntity.ok(RecruitmentDetailResponse.from(
                recruitmentService.update(account.userId(), recruitmentId, request.toCommand())));
    }

    @Override
    @DeleteMapping("/{recruitmentId}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal AuthenticatedAccount account,
                                       @PathVariable long recruitmentId) {
        recruitmentService.delete(account.userId(), recruitmentId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @PostMapping("/{recruitmentId}/trip")
    public ResponseEntity<ConfirmRecruitmentResponse> confirm(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @PathVariable long recruitmentId) {
        long tripId = recruitmentService.confirm(account.userId(), recruitmentId);
        return ResponseEntity.status(HttpStatus.CREATED).body(new ConfirmRecruitmentResponse(tripId));
    }

    // 모집글 조회
    @Override
    @GetMapping("/{recruitmentId:[0-9]+}")
    public ResponseEntity<RecruitmentDetailResponse> find(@AuthenticationPrincipal @Nullable AuthenticatedAccount account,
                                                          @PathVariable long recruitmentId) {
        Long userId = account == null ? null : account.userId();
        return ResponseEntity.ok(RecruitmentDetailResponse.from(recruitmentService.find(userId, recruitmentId)));
    }

    @Override
    @GetMapping
    public ResponseEntity<RecruitmentListResponse> findAll(@Valid @ModelAttribute FindRecruitmentsRequest request) {
        return ResponseEntity.ok(RecruitmentListResponse.from(recruitmentService.findAll(request.toQuery())));
    }

    @Override
    @GetMapping("/me")
    public ResponseEntity<RecruitmentListResponse> findMine(@AuthenticationPrincipal AuthenticatedAccount account,
                                                            @Valid @ModelAttribute FindRecruitmentsRequest request) {
        return ResponseEntity.ok(RecruitmentListResponse.from(
                recruitmentService.findMine(account.userId(), request.toQuery())));
    }

    @Override
    @GetMapping("/joined")
    public ResponseEntity<RecruitmentListResponse> findJoined(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @Valid @ModelAttribute FindRecruitmentsRequest request) {
        return ResponseEntity.ok(RecruitmentListResponse.from(
                recruitmentService.findJoined(account.userId(), request.toQuery())));
    }

    @Override
    @GetMapping("/recommendations")
    public ResponseEntity<RecruitmentListResponse> findRecommended(
            @AuthenticationPrincipal AuthenticatedAccount account,
            @Valid @ModelAttribute FindRecruitmentsRequest request) {
        return ResponseEntity.ok(RecruitmentListResponse.from(
                recruitmentService.findRecommended(account.userId(), request.toQuery())));
    }

    // 멤버 관리
    @Override
    @DeleteMapping("/{recruitmentId}/members/me")
    public ResponseEntity<Void> leave(@AuthenticationPrincipal AuthenticatedAccount account,
                                      @PathVariable long recruitmentId) {
        recruitmentService.leave(account.userId(), recruitmentId);
        return ResponseEntity.noContent().build();
    }

    @Override
    @DeleteMapping("/{recruitmentId}/members/{memberUserId}")
    public ResponseEntity<Void> removeMember(@AuthenticationPrincipal AuthenticatedAccount account,
                                             @PathVariable long recruitmentId, @PathVariable long memberUserId) {
        recruitmentService.removeMember(account.userId(), recruitmentId, memberUserId);
        return ResponseEntity.noContent().build();
    }

    // 멤버 조회
    @Override
    @GetMapping("/{recruitmentId}/members")
    public ResponseEntity<RecruitmentMemberListResponse> findMembersForHost(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable long recruitmentId) {
        return ResponseEntity.ok(RecruitmentMemberListResponse.from(
                recruitmentService.findMembersForHost(account.userId(), recruitmentId)));
    }

    @Override
    @GetMapping("/{recruitmentId}/member-profiles")
    public ResponseEntity<List<RecruitmentProfileResponse>> findMemberProfiles(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable long recruitmentId) {
        return ResponseEntity.ok(recruitmentService.findMemberProfiles(account.userId(), recruitmentId)
                .stream().map(RecruitmentProfileResponse::from).toList());
    }
}
