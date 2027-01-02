package com.daebangg.sayroam.recruitment.application.service;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.notification.application.dto.CreateNotificationCommand;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentChatResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentChat;
import com.daebangg.sayroam.recruitment.domain.RecruitmentChatRepository;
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

@Service
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RecruitmentChatService {
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final RecruitmentRepository recruitmentRepository;
    private final RecruitmentChatRepository chatRepository;
    private final RecruitmentQueryRepository queryRepository;
    private final RoomService roomService;
    private final UserService userService;
    private final NotificationService notificationService;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public RecruitmentChatResult open(long userId, long recruitmentId) {
        // 같은 글에 동시에 문의하거나 모집 조건을 변경하는 경우에도 하나의 방만 연다.
        Recruitment post = lockRecruitment(recruitmentId);
        post.ensureVisible();
        if (post.getHostId() == userId) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
        if (userService.lockActiveUsers(List.of(post.getHostId(), userId)).size() != 2) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE);
        }
        LocalDate today = LocalDate.now(KOREA_ZONE);
        RecruitmentDetailResult.Viewer viewer = queryRepository.findViewer(userId, recruitmentId);
        if (viewer == null || viewer.isChatBlocked()) {
            throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        }
        if (viewer.roomId() != null) return chatResult(userId, viewer.roomId(), today);
        RecruitmentChat chat = openOrRejoin(post, viewer, today, true);
        return chatResult(userId, chat.getRoomId(), today);
    }

    // 신청과 같은 트랜잭션에서 모집글과 회원을 잠근 뒤 호출한다.
    @Transactional(propagation = Propagation.MANDATORY)
    RecruitmentChat chatForApplication(Recruitment post, RecruitmentDetailResult.Viewer viewer,
                                       LocalDate today, boolean fromPost) {
        if (fromPost && viewer.roomId() == null) {
            return openOrRejoin(post, viewer, today, false);
        }
        RecruitmentChat chat = chatRepository.findByRecruitmentIdAndGuestId(post.getId(), viewer.userId())
                .orElseThrow(() -> new BusinessException(CommonErrorCode.ACCESS_DENIED));
        roomService.ensureWritable(chat.getRoomId(), viewer.userId());
        return chat;
    }

    private RecruitmentChat openOrRejoin(Recruitment post, RecruitmentDetailResult.Viewer viewer,
                                         LocalDate today, boolean notifyChat) {
        if (viewer.isChatBlocked()) throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
        switch (viewer.chatAccess(post, today)) {
            case AGE_MISMATCH -> throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_AGE_MISMATCH);
            case GENDER_MISMATCH -> throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_GENDER_MISMATCH);
            case CAN_OPEN -> { }
            default -> {
                post.ensureRecruiting(today);
                throw new BusinessException(CommonErrorCode.ACCESS_DENIED);
            }
        }
        long guestId = viewer.userId();
        var existing = chatRepository.findByRecruitmentIdAndGuestId(post.getId(), guestId);
        if (existing.isPresent()) {
            long roomId = existing.get().getRoomId();
            roomService.join(roomId, guestId);
            roomService.ensureWritable(roomId, guestId);
            return existing.get();
        }

        long roomId = roomService.createForRecruitment(post.getHostId(), guestId);
        RecruitmentChat chat = chatRepository.saveAndFlush(new RecruitmentChat(roomId, post.getId(), guestId));
        if (notifyChat) {
            notificationService.createIfAbsent(new CreateNotificationCommand(post.getHostId(),
                    NotificationType.RECRUITMENT_CHAT_OPENED, NotificationTargetType.RECRUITMENT_CHAT, roomId,
                    "recruitment-chat:" + roomId, "Someone started a conversation about your recruitment.", post.getTitle()));
        }
        return chat;
    }

    public RecruitmentChatResult find(long userId, long roomId) {
        roomService.ensureJoined(roomId, userId);
        return chatResult(userId, roomId, LocalDate.now(KOREA_ZONE));
    }

    private RecruitmentChatResult chatResult(long userId, long roomId, LocalDate today) {
        return queryRepository.findChat(userId, roomId, today)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_NOT_FOUND));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void kick(long userId, long roomId) {
        RecruitmentChat chat = chatRepository.findById(roomId)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_CHAT_NOT_FOUND));
        Recruitment post = lockRecruitment(chat.getRecruitmentId());
        post.requireHost(userId);
        roomService.kick(roomId, userId, chat.getGuestId());
    }

    private Recruitment lockRecruitment(long recruitmentId) {
        return recruitmentRepository.findByIdForUpdate(recruitmentId)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND));
    }
}
