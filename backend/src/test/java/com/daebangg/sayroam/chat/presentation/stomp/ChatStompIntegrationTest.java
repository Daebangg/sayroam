package com.daebangg.sayroam.chat.presentation.stomp;

import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.auth.application.service.AccountWriteService;
import com.daebangg.sayroam.auth.infrastructure.security.AccessTokenProperties;
import com.daebangg.sayroam.chat.infrastructure.persistence.ChatMessageJpaRepository;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.logging.LogCapture;
import com.daebangg.sayroam.global.logging.WebSocketLog;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.room.domain.Room;
import com.daebangg.sayroam.room.domain.RoomMember;
import com.daebangg.sayroam.room.domain.error.RoomErrorCode;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomJpaRepository;
import com.daebangg.sayroam.room.infrastructure.persistence.RoomMemberJpaRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ChatStompIntegrationTest extends DatabaseIntegrationTest {
    private static final Object PROBE = Map.of("probe", true);
    private static final ThreadPoolTaskScheduler RECEIPT_SCHEDULER = receiptScheduler();
    private static final String CLIENT_MESSAGE_ID = "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10";
    private static final String EMAIL = "user@example.com";

    @LocalServerPort
    int port;

    @Autowired
    SimpMessagingTemplate messagingTemplate;

    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    @Autowired
    AccessTokenProperties accessTokenProperties;

    @Autowired
    JwtEncoder jwtEncoder;

    @Autowired
    AccountWriteService accountWrites;

    @Autowired
    RoomService roomService;

    @Autowired
    RoomJpaRepository roomRepository;

    @Autowired
    RoomMemberJpaRepository roomMemberRepository;

    @Autowired
    ChatMessageJpaRepository chatMessageRepository;

    @Autowired
    UserJpaRepository userRepository;

    @Autowired
    TransactionTemplate transactionTemplate;

    @Autowired
    EntityManager entityManager;

    @AfterEach
    void cleanUp() {
        chatMessageRepository.deleteAllInBatch();
        roomMemberRepository.deleteAllInBatch();
        roomRepository.deleteAllInBatch();
        transactionTemplate.executeWithoutResult(status -> {
            entityManager.createQuery("DELETE FROM UserCredential").executeUpdate();
            entityManager.createQuery("DELETE FROM User").executeUpdate();
        });
    }

    @Test
    void 유효한_토큰이면_연결된다() throws Exception {
        // given
        Long userId = saveUser();

        // when
        try (LogCapture capture = new LogCapture(WebSocketLog.class)) {
            StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
            assertThat(session.isConnected()).isTrue();
            await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                    assertThat(capture.events()).anySatisfy(event ->
                            assertThat(event.getKeyValuePairs().toString()).contains("websocket_connected")));
            session.disconnect();
            await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                    assertThat(capture.events()).anySatisfy(event ->
                            assertThat(event.getKeyValuePairs().toString()).contains("websocket_disconnected", "durationMs", "closeCode")));
            assertThat(capture.events().stream().filter(event -> event.getKeyValuePairs().toString().contains("websocket_disconnected")))
                    .hasSize(1);
        }
    }

    @Test
    void 토큰_없이_연결하면_거부한다() {
        // when & then
        assertThatThrownBy(() -> connect(null).get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void 잘못된_토큰으로_연결하면_거부한다() {
        try (LogCapture capture = new LogCapture(WebSocketLog.class)) {
            assertThatThrownBy(() -> connect("invalid-token").get(5, TimeUnit.SECONDS))
                    .isInstanceOf(ExecutionException.class);
            await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                    assertThat(capture.events()).anySatisfy(event ->
                            assertThat(event.getKeyValuePairs().toString()).contains("websocket_frame_rejected", "UNAUTHENTICATED")
                                    .doesNotContain("invalid-token")));
        }
    }

    @Test
    void 만료된_토큰으로_연결하면_거부한다() {
        // given
        Long userId = saveUser();
        String token = tokenExpiringAt(userId, Instant.now().minus(1, ChronoUnit.HOURS));

        // when & then
        assertThatThrownBy(() -> connect(token).get(5, TimeUnit.SECONDS))
                .isInstanceOf(ExecutionException.class);
    }

    @Test
    void 다른_방을_구독하면_거부한다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long otherUserId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(otherUserId), events).get(5, TimeUnit.SECONDS);

        // when
        session.subscribe("/topic/rooms/" + roomId, new StompSessionHandlerAdapter() {
        });

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 방_멤버면_방을_구독한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
        String destination = "/topic/rooms/" + roomId;

        // when
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe(destination, frames);

        // then
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSend(destination, PROBE));
        session.disconnect();
    }

    @Test
    void 방_멤버면_멤버_채널을_구독한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
        String destination = "/topic/rooms/" + roomId + "/members";

        // when
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe(destination, frames);

        // then
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSend(destination, PROBE));
        session.disconnect();
    }

    @Test
    void 다른_방의_멤버_채널을_구독하면_거부한다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long otherUserId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(otherUserId), events).get(5, TimeUnit.SECONDS);

        // when
        session.subscribe("/topic/rooms/" + roomId + "/members", new StompSessionHandlerAdapter() {
        });

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 친구가_참여하면_멤버_채널로_신호를_받는다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long friendId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, ownerId);
        ReceivedFrames frames = subscribeMembers(connect(tokenOf(ownerId)).get(5, TimeUnit.SECONDS), roomId);

        // when
        roomService.join(roomId, friendId);

        // then
        assertThat(frames.messages.poll(5, TimeUnit.SECONDS)).isEmpty();
    }

    @Test
    void 방_채널을_receipt와_함께_구독하면_등록_뒤_RECEIPT를_받는다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);

        // when
        CompletableFuture<Void> receipt = subscribeWithReceipt(session, "/topic/rooms/" + roomId, new ReceivedFrames());

        // then
        assertThat(receipt).succeedsWithin(Duration.ofSeconds(5));
        session.disconnect();
    }

    @Test
    void RECEIPT를_받은_직후_보낸_멤버_신호를_받는다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long friendId = saveUser();
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, ownerId);
        StompSession session = connect(tokenOf(ownerId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames frames = new ReceivedFrames();
        subscribeWithReceipt(session, "/topic/rooms/" + roomId + "/members", frames).get(5, TimeUnit.SECONDS);

        // when
        roomService.join(roomId, friendId);

        // then
        assertThat(frames.messages.poll(5, TimeUnit.SECONDS)).isEmpty();
        session.disconnect();
    }

    @Test
    void 거부된_구독에는_RECEIPT를_보내지_않는다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long otherUserId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(otherUserId), events).get(5, TimeUnit.SECONDS);

        // when
        CompletableFuture<Void> receipt = subscribeWithReceipt(session, "/topic/rooms/" + roomId, new ReceivedFrames());

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(receipt).isNotDone();
    }

    @Test
    void 개인_큐는_receipt와_함께_구독해도_RECEIPT를_보내지_않는다() throws Exception {
        // given
        Long userId = saveUser();
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames frames = new ReceivedFrames();

        // when
        CompletableFuture<Void> receipt = subscribeWithReceipt(session, "/user/queue/messages", frames);

        // then
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/messages", PROBE));
        assertThat(receipt).failsWithin(Duration.ofMillis(500));
        session.disconnect();
    }

    @Test
    void 허용되지_않은_destination을_구독하면_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);

        // when
        session.subscribe("/topic/admin", new StompSessionHandlerAdapter() {
        });

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/queue/messages", "/queue/errors"})
    void 자신의_개인_큐를_구독한다(String queue) throws Exception {
        // given
        Long userId = saveUser();
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);

        // when
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe("/user" + queue, frames);

        // then
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSendToUser(userId.toString(), queue, PROBE));
        session.disconnect();
    }

    @Test
    void 토픽으로_직접_전송하면_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);

        // when
        session.send("/topic/rooms/" + roomId, Map.of("content", "위조"));

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 메시지를_보내면_같은_방_구독자에게_전달된다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long memberId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        joinRoom(roomId, memberId);
        StompSession ownerSession = connect(tokenOf(ownerId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames memberFrames = subscribeRoom(connect(tokenOf(memberId)).get(5, TimeUnit.SECONDS), roomId);

        // when
        send(ownerSession, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        Map<String, Object> message = memberFrames.messages.poll(5, TimeUnit.SECONDS);
        assertThat(message).isNotNull();
        assertThat(message.get("messageId")).isNotNull();
        assertThat(message.get("senderId")).isEqualTo(ownerId.intValue());
        assertThat(message.get("clientMessageId")).isEqualTo(CLIENT_MESSAGE_ID);
        assertThat(message.get("content")).isEqualTo("안녕");
        assertThat(message.get("createdAt")).asString().endsWith("Z");
        assertThat(chatMessageRepository.count()).isEqualTo(1);
    }

    @Test
    void 메시지를_보내면_보낸_사람에게_전송_결과를_전달한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames results = subscribeUserQueue(session, userId, "/queue/messages");

        // when
        send(session, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        Map<String, Object> result = results.messages.poll(5, TimeUnit.SECONDS);
        assertThat(result).isNotNull();
        assertThat(result.get("messageId")).isNotNull();
        assertThat(result.get("clientMessageId")).isEqualTo(CLIENT_MESSAGE_ID);
        assertThat(result.get("createdAt")).asString().endsWith("Z");
    }

    @Test
    void 재전송하면_보낸_사람에게만_다시_전달된다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long memberId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        joinRoom(roomId, memberId);
        StompSession ownerSession = connect(tokenOf(ownerId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames ownerResults = subscribeUserQueue(ownerSession, ownerId, "/queue/messages");
        ReceivedFrames memberFrames = subscribeRoom(connect(tokenOf(memberId)).get(5, TimeUnit.SECONDS), roomId);
        send(ownerSession, roomId, CLIENT_MESSAGE_ID, "안녕");
        Map<String, Object> first = ownerResults.messages.poll(5, TimeUnit.SECONDS);
        assertThat(memberFrames.messages.poll(5, TimeUnit.SECONDS)).isNotNull();

        // when
        send(ownerSession, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        Map<String, Object> resent = ownerResults.messages.poll(5, TimeUnit.SECONDS);
        assertThat(first).isNotNull();
        assertThat(resent).isNotNull();
        assertThat(resent.get("messageId")).isEqualTo(first.get("messageId"));
        assertThat(memberFrames.messages.poll(1, TimeUnit.SECONDS)).isNull();
    }

    @Test
    void 전송에_실패하면_클라이언트_ID와_오류_코드를_보낸_사람에게_전달한다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long nonMemberId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        StompSession session = connect(tokenOf(nonMemberId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames errors = subscribeUserQueue(session, nonMemberId, "/queue/errors");

        // when
        send(session, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        Map<String, Object> error = errors.messages.poll(5, TimeUnit.SECONDS);
        assertThat(error).isNotNull();
        assertThat(error.get("clientMessageId")).isEqualTo(CLIENT_MESSAGE_ID);
        assertThat(error.get("code")).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED.getCode());
        assertThat(session.isConnected()).isTrue();
    }

    @Test
    void 인증에_실패하면_ERROR_프레임에_인증_오류_코드를_담는다() throws Exception {
        // given
        ConnectionEvents events = new ConnectionEvents();

        // when
        connect(null, events);

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
    }

    @Test
    void 구독이_거부되면_ERROR_프레임에_거부_코드를_담는다() throws Exception {
        // given
        Long ownerId = saveUser();
        Long otherUserId = saveUser();
        Long roomId = createRoomJoinedBy(ownerId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(otherUserId), events).get(5, TimeUnit.SECONDS);

        // when
        session.subscribe("/topic/rooms/" + roomId, new StompSessionHandlerAdapter() {
        });

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED.getCode());
    }

    @Test
    void 비밀번호_변경으로_인증_버전이_바뀌면_전송을_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        increaseAuthVersion(userId);

        // when
        send(session, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(chatMessageRepository.count()).isZero();
    }

    @Test
    void 비밀번호_변경으로_인증_버전이_바뀌면_구독을_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        increaseAuthVersion(userId);

        // when
        session.subscribe("/topic/rooms/" + roomId, new StompSessionHandlerAdapter() {
        });

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 탈퇴한_회원의_연결은_전송을_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        withdrawUser(userId);

        // when
        send(session, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
        assertThat(chatMessageRepository.count()).isZero();
    }

    @Test
    void 토큰이_만료되면_수신만_하는_연결도_종료한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenExpiringAt(userId, Instant.now().plusSeconds(2)), events)
                .get(5, TimeUnit.SECONDS);

        // when
        subscribeRoom(session, roomId);

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 비밀번호를_변경하면_수신만_하는_연결도_즉시_종료한다() throws Exception {
        // given
        Long userId = saveVerifiedUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeRoom(session, roomId);

        // when
        accountWrites.change(userId, EMAIL, 0L, "new-hash");

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 탈퇴하면_수신만_하는_연결도_즉시_종료한다() throws Exception {
        // given
        Long userId = saveVerifiedUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeRoom(session, roomId);

        // when
        accountWrites.delete(userId, EMAIL, 0L);

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 방을_나가면_개인_큐로_나간_방을_받는다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        StompSession session = connect(tokenOf(userId)).get(5, TimeUnit.SECONDS);
        ReceivedFrames notices = subscribeUserQueue(session, userId, "/queue/rooms");

        // when
        roomService.leave(roomId, userId);

        // then
        Map<String, Object> notice = notices.messages.poll(5, TimeUnit.SECONDS);
        assertThat(notice).isNotNull();
        assertThat(notice.get("type")).isEqualTo("LEFT");
        assertThat(((Number) notice.get("roomId")).longValue()).isEqualTo(roomId);
    }

    // 클라이언트는 알림을 받고 구독을 해제해야 한다. 유예 시간 뒤에도 남아 있으면 서버가 연결을 끊는다.
    @Test
    void 방을_나간_뒤_구독을_해제하지_않으면_그_방을_구독한_연결을_종료한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeRoom(session, roomId);

        // when
        roomService.leave(roomId, userId);

        // then
        StompHeaders error = events.errorFrame.get(10, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(RoomErrorCode.ROOM_ACCESS_DENIED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 방을_나간_뒤_구독을_해제하지_않으면_멤버_채널을_구독한_연결도_종료한다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeMembers(session, roomId);

        // when
        roomService.leave(roomId, userId);

        // then
        // 나간 회원에게도 멤버 변화 신호가 같은 연결로 동시에 나가 ERROR 프레임보다 연결 종료가 먼저 도착할 수 있다.
        // 오류 코드는 방 채널 종료 테스트가 확인하고, 여기서는 연결이 끊기는지만 확인한다.
        assertThat(events.closed.get(10, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 토큰이_만료되면_ERROR_프레임에_인증_오류_코드를_담는다() throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();

        // when
        connect(tokenExpiringAt(userId, Instant.now().plusSeconds(1)), events).get(5, TimeUnit.SECONDS);

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
    }

    private void increaseAuthVersion(Long userId) {
        transactionTemplate.executeWithoutResult(status -> entityManager
                .createQuery("UPDATE User u SET u.authVersion = u.authVersion + 1 WHERE u.id = :id")
                .setParameter("id", userId)
                .executeUpdate());
    }

    private void withdrawUser(Long userId) {
        transactionTemplate.executeWithoutResult(status -> entityManager
                .createQuery("UPDATE User u SET u.deletedAt = :now WHERE u.id = :id")
                .setParameter("now", LocalDateTime.now(ZoneOffset.UTC))
                .setParameter("id", userId)
                .executeUpdate());
    }

    private ReceivedFrames subscribeUserQueue(StompSession session, Long userId, String queue) throws Exception {
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe("/user" + queue, frames);
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSendToUser(userId.toString(), queue, PROBE));
        return frames;
    }

    private ReceivedFrames subscribeRoom(StompSession session, Long roomId) throws Exception {
        String destination = "/topic/rooms/" + roomId;
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe(destination, frames);
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSend(destination, PROBE));
        return frames;
    }

    private ReceivedFrames subscribeMembers(StompSession session, Long roomId) throws Exception {
        String destination = "/topic/rooms/" + roomId + "/members";
        ReceivedFrames frames = new ReceivedFrames();
        session.subscribe(destination, frames);
        awaitSubscribed(frames, () -> messagingTemplate.convertAndSend(destination, PROBE));
        return frames;
    }

    private CompletableFuture<Void> subscribeWithReceipt(StompSession session, String destination, ReceivedFrames frames) {
        StompHeaders headers = new StompHeaders();
        headers.setDestination(destination);
        headers.setReceipt(UUID.randomUUID().toString());
        CompletableFuture<Void> receipt = new CompletableFuture<>();
        session.subscribe(headers, frames).addReceiptTask(() -> receipt.complete(null));
        return receipt;
    }

    private void send(StompSession session, Long roomId, String clientMessageId, String content) {
        StompHeaders headers = new StompHeaders();
        headers.setDestination("/app/rooms/" + roomId + "/messages");
        headers.setContentType(MediaType.APPLICATION_JSON);
        session.send(headers, Map.of("clientMessageId", clientMessageId, "content", content));
    }

    private void awaitSubscribed(ReceivedFrames frames, Runnable publishProbe) throws Exception {
        for (int attempt = 0; attempt < 50 && !frames.subscribed.isDone(); attempt++) {
            publishProbe.run();
            try {
                frames.subscribed.get(100, TimeUnit.MILLISECONDS);
            } catch (TimeoutException e) {
                // 구독 프레임은 비동기로 처리되므로 다시 확인한다.
            }
        }
        assertThat(frames.subscribed).isCompleted();
    }

    private String tokenOf(Long userId) {
        return accessTokenIssuer.issue(userId, 0).accessToken();
    }

    private String tokenExpiringAt(Long userId, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(accessTokenProperties.issuer())
                .audience(List.of(accessTokenProperties.audience()))
                .subject(userId.toString())
                .issuedAt(expiresAt.minus(1, ChronoUnit.MINUTES))
                .expiresAt(expiresAt)
                .id(UUID.randomUUID().toString())
                .claim("token_use", "access")
                .claim("auth_ver", "0")
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).type("at+jwt").build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private CompletableFuture<StompSession> connect(String token) {
        return connect(token, new ConnectionEvents());
    }

    private CompletableFuture<StompSession> connect(String token, ConnectionEvents events) {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
        // 클라이언트가 RECEIPT를 추적하려면 스케줄러가 있어야 한다. 하트비트는 지금처럼 끈다.
        client.setTaskScheduler(RECEIPT_SCHEDULER);
        client.setDefaultHeartbeat(new long[]{0, 0});
        StompHeaders headers = new StompHeaders();
        if (token != null) {
            headers.add("Authorization", "Bearer " + token);
        }
        return client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers, events);
    }

    private void joinRoom(Long roomId, Long userId) {
        Room room = roomRepository.findById(roomId).orElseThrow();
        roomMemberRepository.save(RoomMember.join(room, userId, LocalDateTime.now(ZoneOffset.UTC)));
    }

    private static class ReceivedFrames extends StompSessionHandlerAdapter {
        final CompletableFuture<Void> subscribed = new CompletableFuture<>();
        final BlockingQueue<Map<String, Object>> messages = new LinkedBlockingQueue<>();

        @Override
        public Type getPayloadType(StompHeaders headers) {
            return Map.class;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void handleFrame(StompHeaders headers, Object payload) {
            Map<String, Object> message = (Map<String, Object>) payload;
            if (message.containsKey("probe")) {
                subscribed.complete(null);
                return;
            }
            messages.add(message);
        }
    }

    private static class ConnectionEvents extends StompSessionHandlerAdapter {
        final CompletableFuture<Throwable> closed = new CompletableFuture<>();
        final CompletableFuture<StompHeaders> errorFrame = new CompletableFuture<>();

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            errorFrame.complete(headers);
        }

        @Override
        public void handleTransportError(StompSession session, Throwable exception) {
            closed.complete(exception);
        }
    }

    private Long saveVerifiedUser() {
        return transactionTemplate.execute(status -> {
            User user = User.verifiedEmailMember(EMAIL, "회원", LocalDateTime.now(ZoneOffset.UTC), "old-hash");
            entityManager.persist(user);
            return user.getId();
        });
    }

    private Long saveUser() {
        User user = User.builder().nickname("회원").role(Role.USER).build();
        return userRepository.save(user).getId();
    }

    private static ThreadPoolTaskScheduler receiptScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setDaemon(true);
        scheduler.setThreadNamePrefix("stomp-test-receipt-");
        scheduler.initialize();
        return scheduler;
    }

    private Long createRoomJoinedBy(Long userId) {
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        return roomId;
    }
}
