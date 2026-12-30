package com.daebangg.sayroam.recruitment.presentation.controller;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentChatService;
import com.daebangg.sayroam.recruitment.presentation.api.RecruitmentChatApi;
import com.daebangg.sayroam.recruitment.presentation.dto.RecruitmentChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(value = "/api", produces = MediaType.APPLICATION_JSON_VALUE)
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@RequiredArgsConstructor
public class RecruitmentChatController implements RecruitmentChatApi {
    private final RecruitmentChatService recruitmentChatService;

    @Override
    @PostMapping("/recruitments/{recruitmentId}/chat")
    public ResponseEntity<RecruitmentChatResponse> open(@AuthenticationPrincipal AuthenticatedAccount account,
                                                        @PathVariable long recruitmentId) {
        return ResponseEntity.ok(RecruitmentChatResponse.from(
                recruitmentChatService.open(account.userId(), recruitmentId)));
    }

    @Override
    @GetMapping("/recruitment-chats/{roomId}")
    public ResponseEntity<RecruitmentChatResponse> find(@AuthenticationPrincipal AuthenticatedAccount account,
                                                        @PathVariable long roomId) {
        return ResponseEntity.ok(RecruitmentChatResponse.from(recruitmentChatService.find(account.userId(), roomId)));
    }

    @Override
    @DeleteMapping("/recruitment-chats/{roomId}/guest")
    public ResponseEntity<Void> kick(@AuthenticationPrincipal AuthenticatedAccount account, @PathVariable long roomId) {
        recruitmentChatService.kick(account.userId(), roomId);
        return ResponseEntity.noContent().build();
    }
}
