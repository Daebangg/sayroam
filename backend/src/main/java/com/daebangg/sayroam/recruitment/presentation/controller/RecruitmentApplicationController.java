package com.daebangg.sayroam.recruitment.presentation.controller;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentApplicationService;
import com.daebangg.sayroam.recruitment.presentation.api.RecruitmentApplicationApi;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentApplicationResponse;
import com.daebangg.sayroam.recruitment.presentation.dto.RespondRecruitmentApplicationRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RecruitmentApplicationController implements RecruitmentApplicationApi {
    private final RecruitmentApplicationService recruitmentApplicationService;

    @Override
    @PostMapping("/recruitments/{recruitmentId}/applications")
    public ResponseEntity<RecruitmentApplicationResponse> apply(@AuthenticationPrincipal AuthenticatedAccount account,
                                                               @PathVariable long recruitmentId,
                                                               @RequestParam(defaultValue = "false") boolean fromPost) {
        return ResponseEntity.status(HttpStatus.CREATED).body(RecruitmentApplicationResponse.from(
                recruitmentApplicationService.apply(account.userId(), recruitmentId, fromPost)));
    }

    @Override
    @DeleteMapping("/recruitment-applications/{applicationId}")
    public ResponseEntity<RecruitmentApplicationResponse> withdraw(@AuthenticationPrincipal AuthenticatedAccount account,
                                                                  @PathVariable long applicationId) {
        return ResponseEntity.ok(RecruitmentApplicationResponse.from(
                recruitmentApplicationService.withdraw(account.userId(), applicationId)));
    }

    @Override
    @PatchMapping(value = "/recruitment-applications/{applicationId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RecruitmentApplicationResponse> respond(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable long applicationId,
            @Valid @RequestBody RespondRecruitmentApplicationRequest request) {
        return ResponseEntity.ok(RecruitmentApplicationResponse.from(
                recruitmentApplicationService.respond(account.userId(), applicationId, request.status())));
    }

    @Override
    @GetMapping("/recruitment-applications/{applicationId:[0-9]+}")
    public ResponseEntity<RecruitmentApplicationResponse> find(@AuthenticationPrincipal AuthenticatedAccount account,
                                                              @PathVariable long applicationId) {
        return ResponseEntity.ok(RecruitmentApplicationResponse.from(
                recruitmentApplicationService.find(account.userId(), applicationId)));
    }

    @Override
    @GetMapping("/recruitments/{recruitmentId}/applications")
    public ResponseEntity<List<RecruitmentApplicationResponse>> findReceived(
            @AuthenticationPrincipal AuthenticatedAccount account, @PathVariable long recruitmentId) {
        return ResponseEntity.ok(recruitmentApplicationService.findReceived(account.userId(), recruitmentId)
                .stream().map(RecruitmentApplicationResponse::from).toList());
    }

    @Override
    @GetMapping("/recruitment-applications/me")
    public ResponseEntity<List<RecruitmentApplicationResponse>> findMine(
            @AuthenticationPrincipal AuthenticatedAccount account) {
        return ResponseEntity.ok(recruitmentApplicationService.findMine(account.userId())
                .stream().map(RecruitmentApplicationResponse::from).toList());
    }
}
