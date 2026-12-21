package com.daebangg.sayroam.room.presentation.event;

import com.daebangg.sayroam.global.websocket.EventType;
import com.daebangg.sayroam.global.websocket.UserEvent;
import com.daebangg.sayroam.global.websocket.UserEventSender;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomJpaRepository;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomMemberJpaRepository;
import com.daebangg.sayroam.room.presentation.dto.RoomLeftPayload;
import com.daebangg.sayroam.room.presentation.dto.RoomMemberChangedPayload;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.domain.event.UserProfileChanged;
import com.daebangg.sayroam.user.domain.event.UserWithdrawn;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;

class RoomMemberPushListenerTest extends DatabaseIntegrationTest {

    @MockitoBean
    UserEventSender sender;

    @Autowired
    RoomService roomService;

    @Autowired
    ApplicationEventPublisher eventPublisher;

    @Autowired
    RoomJpaRepository roomRepository;

    @Autowired
    RoomMemberJpaRepository roomMemberRepository;

    @Autowired
    UserJpaRepository userRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    @AfterEach
    void cleanUp() {
        roomMemberRepository.deleteAllInBatch();
        roomRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void 참여가_커밋되면_그_방의_참여_중인_회원에게_멤버_변화를_보낸다() {
        // given
        Long memberId = saveUser();
        Long joinerId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, memberId);
        clearInvocations(sender);

        // when
        roomService.join(roomId, joinerId);

        // then
        assertThat(memberChangedRecipients(roomId)).containsExactlyInAnyOrder(memberId, joinerId);
    }

    @Test
    void 나가면_남은_회원에게_멤버_변화를_보낸다() {
        // given
        Long stayerId = saveUser();
        Long leaverId = saveUser();
        Long roomId = createRoomJoinedBy(stayerId, leaverId);
        clearInvocations(sender);

        // when
        roomService.leave(roomId, leaverId);

        // then
        assertThat(memberChangedRecipients(roomId)).containsExactly(stayerId);
    }

    @Test
    void 나가면_나간_회원에게_방_나감을_보낸다() {
        // given
        Long stayerId = saveUser();
        Long leaverId = saveUser();
        Long roomId = createRoomJoinedBy(stayerId, leaverId);
        clearInvocations(sender);

        // when
        roomService.leave(roomId, leaverId);

        // then
        then(sender).should().send(List.of(leaverId), new UserEvent(EventType.ROOM_LEFT, new RoomLeftPayload(roomId)));
    }

    @Test
    void 멤버_변화를_보내지_못해도_나간_회원에게는_방_나감을_보낸다() {
        // given
        Long stayerId = saveUser();
        Long leaverId = saveUser();
        Long roomId = createRoomJoinedBy(stayerId, leaverId);
        clearInvocations(sender);
        willThrow(new MessageDeliveryException("broker down")).given(sender).send(any(), eq(memberChanged(roomId)));

        // when
        roomService.leave(roomId, leaverId);

        // then
        then(sender).should().send(List.of(leaverId), new UserEvent(EventType.ROOM_LEFT, new RoomLeftPayload(roomId)));
    }

    @Test
    void 참여가_롤백되면_보내지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();

        // when
        transactionTemplate.executeWithoutResult(status -> {
            roomService.join(roomId, userId);
            status.setRollbackOnly();
        });

        // then
        then(sender).shouldHaveNoInteractions();
    }

    @Test
    void 프로필이_바뀌면_나간_방을_포함해_회원이_속했던_방의_참여_중인_회원에게_보낸다() {
        // given
        Long userId = saveUser();
        Long stayerId = saveUser();
        Long otherId = saveUser();
        Long joinedRoomId = createRoomJoinedBy(userId);
        Long leftRoomId = createRoomJoinedBy(userId, stayerId);
        roomService.leave(leftRoomId, userId);
        Long otherRoomId = createRoomJoinedBy(otherId);
        clearInvocations(sender);

        // when
        transactionTemplate.executeWithoutResult(status ->
                eventPublisher.publishEvent(new UserProfileChanged(userId)));

        // then
        assertThat(memberChangedRecipients(joinedRoomId)).containsExactly(userId);
        assertThat(memberChangedRecipients(leftRoomId)).containsExactly(stayerId);
        then(sender).should(never()).send(any(), eq(memberChanged(otherRoomId)));
    }

    @Test
    void 탈퇴하면_회원이_속했던_방에_멤버_변화를_보낸다() {
        // given
        Long userId = saveUser();
        Long memberId = saveUser();
        Long roomId = createRoomJoinedBy(userId, memberId);
        clearInvocations(sender);

        // when
        transactionTemplate.executeWithoutResult(status ->
                eventPublisher.publishEvent(new UserWithdrawn(userId)));

        // then
        assertThat(memberChangedRecipients(roomId)).containsExactlyInAnyOrder(userId, memberId);
    }

    @Test
    void 한_방에_보내지_못해도_나머지_방에는_보낸다() {
        // given
        Long userId = saveUser();
        Long failingRoomId = createRoomJoinedBy(userId);
        Long roomId = createRoomJoinedBy(userId);
        clearInvocations(sender);
        willThrow(new MessageDeliveryException("broker down"))
                .given(sender).send(any(), eq(memberChanged(failingRoomId)));

        // when
        transactionTemplate.executeWithoutResult(status ->
                eventPublisher.publishEvent(new UserProfileChanged(userId)));

        // then
        assertThat(memberChangedRecipients(roomId)).containsExactly(userId);
    }

    @Test
    void 보내지_못해도_참여는_성공한다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        willThrow(new MessageDeliveryException("broker down")).given(sender).send(any(), any());

        // when
        roomService.join(roomId, userId);

        // then
        assertThat(roomService.countJoinedMembers(roomId)).isEqualTo(1);
    }

    private Collection<Long> memberChangedRecipients(Long roomId) {
        ArgumentCaptor<Collection<Long>> recipients = ArgumentCaptor.captor();
        then(sender).should().send(recipients.capture(), eq(memberChanged(roomId)));
        return recipients.getValue();
    }

    private UserEvent memberChanged(Long roomId) {
        return new UserEvent(EventType.MEMBER_CHANGED, new RoomMemberChangedPayload(roomId));
    }

    private Long saveUser() {
        User user = User.builder().nickname("여행자").role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private Long createRoomJoinedBy(Long... userIds) {
        Long roomId = roomService.createForTrip();
        for (Long userId : userIds) {
            roomService.join(roomId, userId);
        }
        return roomId;
    }
}
