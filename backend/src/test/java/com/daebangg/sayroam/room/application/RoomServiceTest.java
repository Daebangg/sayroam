package com.daebangg.sayroam.room.application;

import com.daebangg.sayroam.chat.application.service.ChatMessageService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.room.application.dto.RoomMemberProfileResult;
import com.daebangg.sayroam.room.application.dto.RoomSummaryResult;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.room.domain.Room;
import com.daebangg.sayroam.room.domain.RoomMemberStatus;
import com.daebangg.sayroam.room.domain.RoomStatus;
import com.daebangg.sayroam.room.domain.RoomType;
import com.daebangg.sayroam.room.domain.error.RoomErrorCode;
import com.daebangg.sayroam.room.domain.event.RoomMemberJoined;
import com.daebangg.sayroam.room.domain.event.RoomMemberLeft;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomJpaRepository;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomMemberJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@RecordApplicationEvents
class RoomServiceTest extends DatabaseIntegrationTest {

    @Autowired
    RoomService roomService;

    @Autowired
    ChatMessageService chatMessageService;

    @Autowired
    ApplicationEvents events;

    @Autowired
    RoomJpaRepository roomRepository;

    @Autowired
    RoomMemberJpaRepository roomMemberRepository;

    @Autowired
    UserJpaRepository userRepository;

    @Autowired
    EntityManager entityManager;

    @Autowired
    TransactionTemplate transactionTemplate;

    @AfterEach
    void cleanUp() {
        roomMemberRepository.deleteAllInBatch();
        roomRepository.deleteAllInBatch();
        userRepository.deleteAllInBatch();
    }

    @Test
    void 여행과_동행_방을_각각의_유형으로_저장하고_조회한다() {
        Long tripRoomId = roomService.createForTrip();
        Long companionRoomId = roomService.createForCompanion();

        assertThat(tripRoomId).isNotEqualTo(companionRoomId);
        assertThat(roomRepository.findById(tripRoomId)).map(Room::getType).contains(RoomType.TRIP);
        assertThat(roomRepository.findById(companionRoomId)).map(Room::getType).contains(RoomType.COMPANION);
    }

    @Test
    void 방을_반복해서_종료해도_대상_방만_종료되고_참여자는_유지된다() {
        Long member = saveUser();
        Long trip = createRoomJoinedBy(member);
        Long companion = roomService.createForCompanion();
        roomService.join(companion, member);

        roomService.close(companion);
        roomService.close(companion);

        assertThat(roomRepository.findById(companion)).map(Room::getStatus).contains(RoomStatus.CLOSED);
        assertThat(roomRepository.findById(trip)).map(Room::getStatus).contains(RoomStatus.ACTIVE);
        assertThatCode(() -> roomService.ensureJoined(companion, member)).doesNotThrowAnyException();
        assertThat(events.stream(RoomMemberLeft.class)).isEmpty();
    }

    @Test
    void 호출한_트랜잭션이_취소되면_방_종료도_취소된다() {
        Long roomId = roomService.createForTrip();
        transactionTemplate.executeWithoutResult(status -> {
            roomService.close(roomId);
            entityManager.flush();
            status.setRollbackOnly();
        });
        assertThat(roomRepository.findById(roomId)).map(Room::getStatus).contains(RoomStatus.ACTIVE);
    }

    @Test
    void 존재하지_않는_방은_종료할_수_없다() {
        assertThatThrownBy(() -> roomService.close(Long.MAX_VALUE))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_NOT_FOUND));
    }

    @Test
    void 방_멤버가_아니면_접근을_거부한다() {
        // given
        Long owner_id = saveUser();
        Long roomId = createRoomJoinedBy(owner_id);
        Long noneMemberId = 999L;

        assertThatThrownBy(() -> roomService.ensureJoined(roomId, noneMemberId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED));
    }

    @Test
    void 참여_중인_멤버면_접근을_허용한다() {
        Long userId = saveUser();

        Long roomId = createRoomJoinedBy(userId);

        assertThatCode(() -> roomService.ensureJoined(roomId, userId))
                .doesNotThrowAnyException();
    }

    @Test
    void 없는_방이면_접근을_거부한다() {
        // given
        Long userId = saveUser();
        Long nonExistentRoomId = 999L;

        assertThatThrownBy(() -> roomService.ensureJoined(nonExistentRoomId, userId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED));
    }

    @Test
    void 나가면_방에_접근할_수_없다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);

        // when
        roomService.leave(roomId, userId);

        // then
        assertThatThrownBy(() -> roomService.ensureJoined(roomId, userId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> {
                            assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED);
                        });
    }

    @Test
    void 나가면_멤버_나감_이벤트를_발행한다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);

        // when
        roomService.leave(roomId, userId);

        // then
        assertThat(events.stream(RoomMemberLeft.class))
                .containsExactly(new RoomMemberLeft(roomId, userId));
    }

    @Test
    void 이미_나간_멤버가_다시_나가면_이벤트를_발행하지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        roomService.leave(roomId, userId);
        events.clear();

        // when
        assertThatThrownBy(() -> roomService.leave(roomId, userId))
                .isInstanceOf(BusinessException.class);

        // then
        assertThat(events.stream(RoomMemberLeft.class)).isEmpty();
    }

    @Test
    void 참여하지_않은_방은_나갈_수_없다() {
        // given
        Long ownerId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        Long outsiderId = saveUser();

        // when & then
        assertThatThrownBy(() -> roomService.leave(roomId, outsiderId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED));
    }

    @Test
    void 처음_읽으면_읽은_위치를_기록한다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);

        // when
        roomService.advanceLastRead(roomId, userId, 120L);

        // then
        assertThat(lastReadMessageId(roomId, userId)).isEqualTo(120L);
    }

    @Test
    void 더_뒤의_메시지를_읽으면_읽은_위치를_옮긴다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        roomService.advanceLastRead(roomId, userId, 120L);

        // when
        roomService.advanceLastRead(roomId, userId, 150L);

        // then
        assertThat(lastReadMessageId(roomId, userId)).isEqualTo(150L);
    }

    @Test
    void 저장된_위치보다_앞선_메시지를_읽어도_읽은_위치를_유지한다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        roomService.advanceLastRead(roomId, userId, 150L);

        // when
        roomService.advanceLastRead(roomId, userId, 120L);

        // then
        assertThat(lastReadMessageId(roomId, userId)).isEqualTo(150L);
    }

    @Test
    void 나간_멤버의_읽은_위치는_바꾸지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        roomService.advanceLastRead(roomId, userId, 120L);
        roomService.leave(roomId, userId);

        // when
        roomService.advanceLastRead(roomId, userId, 150L);

        // then
        assertThat(lastReadMessageId(roomId, userId)).isEqualTo(120L);
    }

    @Test
    void 방_멤버의_닉네임과_프로필_이미지를_돌려준다() {
        // given
        Long ownerId = saveUser("민수", "https://example.com/minsu.png");
        Long memberId = saveUser("지영", null);
        Long roomId = createRoomJoinedBy(ownerId);
        roomService.join(roomId, memberId);

        // when
        List<RoomMemberProfileResult> members = roomService.findMembers(roomId, ownerId);

        // then
        assertThat(members)
                .extracting(RoomMemberProfileResult::userId, RoomMemberProfileResult::nickname,
                        RoomMemberProfileResult::profileImageUrl, RoomMemberProfileResult::status)
                .containsExactlyInAnyOrder(
                        tuple(ownerId, "민수", "https://example.com/minsu.png", RoomMemberStatus.JOINED),
                        tuple(memberId, "지영", null, RoomMemberStatus.JOINED));
    }

    @Test
    void 나간_멤버도_나간_상태로_돌려준다() {
        // given
        Long ownerId = saveUser();
        Long leftId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        roomService.join(roomId, leftId);
        roomService.leave(roomId, leftId);

        // when
        List<RoomMemberProfileResult> members = roomService.findMembers(roomId, ownerId);

        // then
        assertThat(members)
                .extracting(RoomMemberProfileResult::userId, RoomMemberProfileResult::status)
                .containsExactlyInAnyOrder(
                        tuple(ownerId, RoomMemberStatus.JOINED),
                        tuple(leftId, RoomMemberStatus.LEFT));
    }

    @Test
    void 탈퇴한_멤버는_탈퇴한_회원_이름으로_돌려준다() {
        // given
        Long ownerId = saveUser();
        Long withdrawnId = saveUser("지영", "https://example.com/jiyoung.png");
        Long roomId = createRoomJoinedBy(ownerId);
        roomService.join(roomId, withdrawnId);
        withdraw(withdrawnId);

        // when
        List<RoomMemberProfileResult> members = roomService.findMembers(roomId, ownerId);

        // then
        assertThat(members)
                .filteredOn(member -> member.userId().equals(withdrawnId))
                .singleElement()
                .satisfies(member -> {
                    assertThat(member.nickname()).isEqualTo("탈퇴한 회원");
                    assertThat(member.profileImageUrl()).isNull();
                });
    }

    @Test
    void 참여하지_않은_회원은_멤버_목록을_볼_수_없다() {
        // given
        Long ownerId = saveUser();
        Long outsiderId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);

        // when & then
        assertThatThrownBy(() -> roomService.findMembers(roomId, outsiderId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED));
    }

    @Test
    void 방을_나간_회원은_멤버_목록을_볼_수_없다() {
        // given
        Long ownerId = saveUser();
        Long leftId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        roomService.join(roomId, leftId);
        roomService.leave(roomId, leftId);

        // when & then
        assertThatThrownBy(() -> roomService.findMembers(roomId, leftId))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED));
    }

    @Test
    void 여행_방을_만들면_멤버가_없는_방이_생긴다() {
        // when
        Long roomId = roomService.createForTrip();

        // then
        assertThat(roomRepository.findById(roomId)).isPresent();
        assertThat(roomService.countJoinedMembers(roomId)).isZero();
    }

    @Test
    void 방에_참여시키면_참여_중이_된다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();

        // when
        roomService.join(roomId, userId);

        // then
        assertThatCode(() -> roomService.ensureJoined(roomId, userId)).doesNotThrowAnyException();
    }

    @Test
    void 나갔던_회원을_참여시키면_다시_참여_중이_된다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        roomService.leave(roomId, userId);

        // when
        roomService.join(roomId, userId);

        // then
        assertThatCode(() -> roomService.ensureJoined(roomId, userId)).doesNotThrowAnyException();
        assertThat(roomMemberRepository.count()).isEqualTo(1);
    }

    @Test
    void 이미_참여_중인_회원을_다시_참여시켜도_멤버가_늘지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);

        // when
        roomService.join(roomId, userId);

        // then
        assertThat(roomService.countJoinedMembers(roomId)).isEqualTo(1);
    }

    @Test
    void 참여_중인_멤버_수에는_나간_멤버를_세지_않는다() {
        // given
        Long firstId = saveUser();
        Long secondId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, firstId);
        roomService.join(roomId, secondId);
        roomService.leave(roomId, secondId);

        // when
        long count = roomService.countJoinedMembers(roomId);

        // then
        assertThat(count).isEqualTo(1);
    }

    @Test
    void 방에_참여하면_멤버_참여_이벤트를_발행한다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();

        // when
        roomService.join(roomId, userId);

        // then
        assertThat(events.stream(RoomMemberJoined.class))
                .containsExactly(new RoomMemberJoined(roomId, userId));
    }

    @Test
    void 나갔던_회원을_다시_참여시키면_멤버_참여_이벤트를_발행한다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        roomService.leave(roomId, userId);
        events.clear();

        // when
        roomService.join(roomId, userId);

        // then
        assertThat(events.stream(RoomMemberJoined.class))
                .containsExactly(new RoomMemberJoined(roomId, userId));
    }

    @Test
    void 이미_참여_중인_회원을_다시_참여시키면_이벤트를_발행하지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        events.clear();

        // when
        roomService.join(roomId, userId);

        // then
        assertThat(events.stream(RoomMemberJoined.class)).isEmpty();
    }

    @Test
    void 회원의_방_목록에는_나간_방도_포함된다() {
        // given
        Long userId = saveUser();
        Long otherId = saveUser();
        Long joinedRoomId = roomService.createForTrip();
        Long leftRoomId = roomService.createForTrip();
        Long otherRoomId = roomService.createForTrip();
        roomService.join(joinedRoomId, userId);
        roomService.join(leftRoomId, userId);
        roomService.leave(leftRoomId, userId);
        roomService.join(otherRoomId, otherId);

        // when
        List<Long> roomIds = roomService.findRoomIds(userId);

        // then
        assertThat(roomIds).containsExactlyInAnyOrder(joinedRoomId, leftRoomId);
    }

    @Test
    void 방의_참여_중인_회원_ID를_돌려준다() {
        // given
        Long firstId = saveUser();
        Long secondId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, firstId);
        roomService.join(roomId, secondId);

        // when
        List<Long> userIds = roomService.findJoinedUserIds(roomId);

        // then
        assertThat(userIds).containsExactlyInAnyOrder(firstId, secondId);
    }

    @Test
    void 참여_중인_회원_ID에는_나간_회원과_다른_방_회원을_넣지_않는다() {
        // given
        Long joinedId = saveUser();
        Long leftId = saveUser();
        Long otherRoomUserId = saveUser();
        Long roomId = roomService.createForTrip();
        Long otherRoomId = roomService.createForTrip();
        roomService.join(roomId, joinedId);
        roomService.join(roomId, leftId);
        roomService.leave(roomId, leftId);
        roomService.join(otherRoomId, otherRoomUserId);

        // when
        List<Long> userIds = roomService.findJoinedUserIds(roomId);

        // then
        assertThat(userIds).containsExactly(joinedId);
    }

    @Test
    void 회원이_참여_중인_방을_모두_나간다() {
        // given
        Long userId = saveUser();
        Long otherId = saveUser();
        Long firstRoomId = roomService.createForTrip();
        Long secondRoomId = roomService.createForTrip();
        roomService.join(firstRoomId, userId);
        roomService.join(firstRoomId, otherId);
        roomService.join(secondRoomId, userId);

        // when
        roomService.leaveAll(userId);

        // then
        assertThat(roomService.countJoinedMembers(firstRoomId)).isEqualTo(1);
        assertThat(roomService.countJoinedMembers(secondRoomId)).isZero();
        assertThatCode(() -> roomService.ensureJoined(firstRoomId, otherId))
                .doesNotThrowAnyException();
    }

    @Test
    void 이미_나간_방이_있어도_참여_중인_방만_나간다() {
        // given
        Long userId = saveUser();
        Long joinedRoomId = roomService.createForTrip();
        Long leftRoomId = roomService.createForTrip();
        roomService.join(joinedRoomId, userId);
        roomService.join(leftRoomId, userId);
        roomService.leave(leftRoomId, userId);

        // when
        roomService.leaveAll(userId);

        // then
        assertThat(roomService.countJoinedMembers(joinedRoomId)).isZero();
        assertThat(roomService.countJoinedMembers(leftRoomId)).isZero();
    }

    @Test
    void 참여_중인_방이_없어도_실패하지_않는다() {
        // given
        Long userId = saveUser();

        // when & then
        assertThatCode(() -> roomService.leaveAll(userId)).doesNotThrowAnyException();
    }

    @Test
    void 모든_방을_나가도_멤버_나감_이벤트를_발행하지_않는다() {
        // given
        Long userId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        events.clear();

        // when
        roomService.leaveAll(userId);

        // then
        assertThat(events.stream(RoomMemberLeft.class)).isEmpty();
    }

    @Test
    void 내_방_목록은_참여_중인_방의_상대와_미읽음을_회원별로_보여준다() {
        transactionTemplate.executeWithoutResult(status -> {
            status.setRollbackOnly();
            Long alice = saveUser("앨리스", null);
            Long bob = saveUser("밥", null);
            Long trip = createRoomJoinedBy(alice);
            Long companion = roomService.createForCompanion();
            roomService.join(companion, alice);
            roomService.join(companion, bob);
            chatMessageService.send(companion, bob, UUID.randomUUID().toString(), "안녕하세요");
            chatMessageService.send(companion, alice, UUID.randomUUID().toString(), "반갑습니다");
            chatMessageService.send(companion, alice, UUID.randomUUID().toString(), "언제 만날까요?");

            assertThat(roomService.findMyRooms(alice))
                    .extracting(RoomSummaryResult::roomId, RoomSummaryResult::companionNickname,
                            RoomSummaryResult::lastMessage, RoomSummaryResult::unreadCount)
                    .containsExactly(tuple(companion, "밥", "언제 만날까요?", 1L), tuple(trip, null, null, 0L));
            assertThat(roomService.findMyRooms(bob))
                    .extracting(RoomSummaryResult::companionNickname, RoomSummaryResult::unreadCount)
                    .containsExactly(tuple("앨리스", 2L));
            roomService.leave(companion, bob);
            assertThat(roomService.findMyRooms(bob)).isEmpty();
        });
    }

    private Long saveUser() {
        User user = User.builder().nickname("방장").role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private Long saveUser(String nickname, String profileImageUrl) {
        User user = User.builder().nickname(nickname).profileImageUrl(profileImageUrl).role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private void withdraw(Long userId) {
        transactionTemplate.executeWithoutResult(status -> userRepository.findById(userId).orElseThrow()
                .withdraw(LocalDateTime.now(ZoneOffset.UTC)));
    }

    private Long lastReadMessageId(Long roomId, Long userId) {
        return roomMemberRepository.findByRoomIdAndUserId(roomId, userId).orElseThrow().getLastReadMessageId();
    }

    private Long createRoomJoinedBy(Long userId) {
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        return roomId;
    }
}
