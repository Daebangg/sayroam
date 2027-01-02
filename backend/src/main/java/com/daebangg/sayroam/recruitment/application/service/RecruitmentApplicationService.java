package com.daebangg.sayroam.recruitment.application.service;

import com.daebangg.sayroam.chat.application.service.ChatMessageService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.notification.application.dto.CreateNotificationCommand;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplicationRepository;
import com.daebangg.sayroam.recruitment.domain.RecruitmentChat;
import com.daebangg.sayroam.recruitment.domain.RecruitmentRepository;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.user.application.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RecruitmentApplicationService {
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final RecruitmentApplicationRepository recruitmentApplicationRepository;
    private final RecruitmentChatService recruitmentChatService;
    private final RecruitmentRepository recruitmentRepository;
    private final RecruitmentQueryRepository recruitmentQueryRepository;
    private final RecruitmentService recruitmentService;
    private final RoomService roomService;
    private final ChatMessageService chatMessageService;
    private final UserService userService;
    private final NotificationService notificationService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecruitmentApplicationResult apply(long userId, long recruitmentId, boolean fromPost) {
        Recruitment post = lockRecruitment(recruitmentId);
        post.ensureVisible();
        if (post.getHostId() == userId) throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        if (userService.lockActiveUsers(List.of(post.getHostId(), userId)).size() != 2) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE);
        }
        LocalDate today = LocalDate.now(KOREA_ZONE);
        RecruitmentDetailResult.Viewer viewer = recruitmentQueryRepository.findViewer(userId, post.getId());
        if (viewer == null) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
        RecruitmentChat chat = recruitmentChatService.chatForApplication(post, viewer, today, fromPost);
        RecruitmentApplication application = RecruitmentApplication.apply(
                userId, post, chat, viewer.memberStatus(), viewer.pending(), today);
        post.requireParticipationConditions(viewer.birthDate(), viewer.gender(), today);
        long messageId = chatMessageService.send(chat.getRoomId(), userId, UUID.randomUUID().toString(),
                "동행 참여 신청").messageId();
        application.attachMessage(messageId);
        recruitmentApplicationRepository.save(application);
        notifyApplication(post.getHostId(), application.getId(), NotificationType.RECRUITMENT_APPLIED,
                "You received a new recruitment application.", post.getTitle());
        return findApplication(userId, application.getId(), today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecruitmentApplicationResult withdraw(long userId, long applicationId) {
        Recruitment post = lockForApplication(userId, applicationId);
        RecruitmentApplication application = getApplication(applicationId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        application.withdraw(userId, post, today);
        RecruitmentApplicationResult result = findApplication(userId, applicationId, today);
        return sendOutcome(application, result, userId, "참여 신청을 취소했어요.");
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecruitmentApplicationResult respond(long userId, long applicationId, RecruitmentApplication.Decision decision) {
        Recruitment post = lockForApplication(userId, applicationId);
        RecruitmentApplication application = getApplication(applicationId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        long applicantId = application.getApplicantId();
        if (application.respond(userId, post, decision, today)) {
            recruitmentService.addMember(userId, post.getId(), applicantId);
            notifyApplication(applicantId, applicationId, NotificationType.RECRUITMENT_ACCEPTED,
                    "Your recruitment application was accepted.", post.getTitle());
        } else {
            notifyApplication(applicantId, applicationId, NotificationType.RECRUITMENT_REJECTED,
                    "Your recruitment application was declined.", post.getTitle());
        }
        RecruitmentApplicationResult result = findApplication(userId, applicationId, today);
        String message = decision == RecruitmentApplication.Decision.ACCEPTED
                ? result.applicant().nickname() + "님이 동행에 참여했어요."
                : "참여 신청이 거절됐어요.";
        return sendOutcome(application, result, userId, message);
    }

    private RecruitmentApplicationResult sendOutcome(RecruitmentApplication application,
                                                    RecruitmentApplicationResult result, long senderId, String content) {
        // 퇴장한 사용자의 신청 처리 권한은 유지하되 퇴장한 방에 그 사람 명의로 발송하지 않는다.
        if (!roomService.findJoinedUserIds(result.roomId()).contains(senderId)) return result;
        long messageId = chatMessageService.send(result.roomId(), senderId, UUID.randomUUID().toString(), content)
                .messageId();
        application.attachOutcomeMessage(messageId);
        return new RecruitmentApplicationResult(result.applicationId(), result.recruitmentId(), result.roomId(),
                result.messageId(), messageId, result.applicant(), result.status());
    }

    public RecruitmentApplicationResult find(long userId, long applicationId) {
        return findApplication(userId, applicationId, LocalDate.now(KOREA_ZONE));
    }

    public List<RecruitmentApplicationResult> findReceived(long userId, long recruitmentId) {
        Recruitment post = recruitmentRepository.findById(recruitmentId)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND));
        post.requireHost(userId);
        return recruitmentQueryRepository.findReceivedApplications(userId, recruitmentId, LocalDate.now(KOREA_ZONE));
    }

    public List<RecruitmentApplicationResult> findMine(long userId) {
        return recruitmentQueryRepository.findSentApplications(userId, LocalDate.now(KOREA_ZONE));
    }

    // 모집글을 잠근 변경 트랜잭션 안에서만 대기 신청을 일괄 처리한다.
    @Transactional(propagation = Propagation.MANDATORY)
    public void cancelForPlanChange(long recruitmentId, String title) {
        List<RecruitmentApplication> pending = recruitmentApplicationRepository.findPendingByRecruitmentId(recruitmentId);
        for (RecruitmentApplication application : pending) {
            application.cancelForPlanChange();
            notifyApplication(application.getApplicantId(), application.getId(), NotificationType.RECRUITMENT_PLAN_CHANGED,
                    "The recruitment conditions changed. Please review the post and apply again.", title);
        }
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void closePending(long recruitmentId) {
        recruitmentApplicationRepository.findPendingByRecruitmentId(recruitmentId)
                .forEach(RecruitmentApplication::close);
    }

    private void notifyApplication(long userId, long applicationId, NotificationType type, String content, String title) {
        notificationService.createIfAbsent(new CreateNotificationCommand(userId, type,
                NotificationTargetType.RECRUITMENT_APPLICATION, applicationId,
                "recruitment-application:" + applicationId + ":" + type.name(), content, title));
    }

    private Recruitment lockForApplication(long userId, long applicationId) {
        long recruitmentId = recruitmentApplicationRepository.findRecruitmentId(userId, applicationId)
                .orElseThrow(this::notFound);
        return lockRecruitment(recruitmentId);
    }

    private Recruitment lockRecruitment(long recruitmentId) {
        return recruitmentRepository.findByIdForUpdate(recruitmentId)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND));
    }

    private RecruitmentApplication getApplication(long applicationId) {
        return recruitmentApplicationRepository.findById(applicationId).orElseThrow(this::notFound);
    }

    private RecruitmentApplicationResult findApplication(long userId, long applicationId, LocalDate today) {
        return recruitmentQueryRepository.findApplication(userId, applicationId, today).orElseThrow(this::notFound);
    }

    private BusinessException notFound() {
        return new BusinessException(RecruitmentErrorCode.RECRUITMENT_APPLICATION_NOT_FOUND);
    }
}
