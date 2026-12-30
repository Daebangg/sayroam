package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.auth.application.service.AccountWriteService;
import com.daebangg.sayroam.auth.infrastructure.security.AccessTokenProperties;
import com.daebangg.sayroam.chat.infrastructure.persistence.ChatMessageJpaRepository;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.logging.LogCapture;
import com.daebangg.sayroam.global.logging.WebSocketLog;
import com.daebangg.sayroam.room.application.service.RoomService;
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
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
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
import org.springframework.web.client.RestClient;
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
import java.util.ArrayList;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

// 웹소켓은 수신 전용이다. 회원은 /user/queue/events 하나만 구독하고, 메시지는 HTTP로 보낸다.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StompIntegrationTest extends DatabaseIntegrationTest {
    private static final String EVENT_QUEUE = "/user/queue/events";
    private static final ThreadPoolTaskScheduler RECEIPT_SCHEDULER = receiptScheduler();
    private static final String CLIENT_MESSAGE_ID = "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10";
    private static final String EMAIL = "user@example.com";

    @LocalServerPort
    int port;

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

    private final List<WebSocketStompClient> clients = new ArrayList<>();
    private final List<CompletableFuture<StompSession>> connections = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        closeConnections();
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

    // 조용히 끊긴 연결을 양쪽이 알아채도록 서버가 10초 간격 heartbeat를 제안한다.
    @Test
    void 연결하면_서버가_heartbeat_간격을_알려준다() throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();

        // when
        connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);

        // then
        assertThat(events.connected.get(5, TimeUnit.SECONDS).getHeartbeat()).containsExactly(10000, 10000);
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

    // 세션 전용 주소(/queue/events-user...)를 직접 구독하면 다른 세션의 이벤트를 받을 수 있으므로 막는다.
    @ParameterizedTest
    @ValueSource(strings = {"/topic/rooms/1", "/queue/events", "/app/rooms/1/messages", "/user/queue/messages"})
    void 개인_이벤트_큐가_아닌_곳을_구독하면_접근_거부로_종료한다(String destination) throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);

        // when
        session.subscribe(destination, new StompSessionHandlerAdapter() {
        });

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.ACCESS_DENIED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 웹소켓으로_메시지를_보내면_접근_거부로_종료하고_저장하지_않는다() throws Exception {
        // given
        Long userId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);

        // when
        StompHeaders headers = new StompHeaders();
        headers.setDestination("/app/rooms/" + roomId + "/messages");
        headers.setContentType(MediaType.APPLICATION_JSON);
        session.send(headers, Map.of("clientMessageId", CLIENT_MESSAGE_ID, "content", "안녕"));

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.ACCESS_DENIED.getCode());
        assertThat(chatMessageRepository.count()).isZero();
    }

    @Test
    void 비밀번호_변경으로_인증_버전이_바뀌면_구독을_거부한다() throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        increaseAuthVersion(userId);

        // when
        session.subscribe(EVENT_QUEUE, new StompSessionHandlerAdapter() {
        });

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void HTTP로_보낸_메시지를_방에_참여_중인_회원이_이벤트로_받는다() throws Exception {
        // given
        Long senderId = saveUser();
        Long memberId = saveUser();
        Long roomId = createRoomJoinedBy(senderId);
        roomService.join(roomId, memberId);
        ReceivedFrames senderEvents = subscribeEvents(connect(tokenOf(senderId)).get(5, TimeUnit.SECONDS));
        ReceivedFrames memberEvents = subscribeEvents(connect(tokenOf(memberId)).get(5, TimeUnit.SECONDS));

        // when
        HttpStatusCode status = sendMessage(senderId, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        assertThat(status).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> event = memberEvents.messages.poll(5, TimeUnit.SECONDS);
        assertThat(event).containsEntry("type", "MESSAGE_CREATED");
        assertThat(payloadOf(event))
                .containsEntry("senderId", senderId.intValue())
                .containsEntry("clientMessageId", CLIENT_MESSAGE_ID)
                .containsEntry("content", "안녕");
        assertThat(roomIdOf(event)).isEqualTo(roomId);
        assertThat(payloadOf(event).get("createdAt")).asString().endsWith("Z");
        assertThat(senderEvents.messages.poll(5, TimeUnit.SECONDS)).containsEntry("type", "MESSAGE_CREATED");
    }

    @Test
    void 방을_나간_회원은_그_방의_메시지_이벤트를_받지_않는다() throws Exception {
        // given
        Long senderId = saveUser();
        Long leftId = saveUser();
        Long roomId = createRoomJoinedBy(senderId);
        roomService.join(roomId, leftId);
        roomService.leave(roomId, leftId);
        ReceivedFrames leftEvents = subscribeEvents(connect(tokenOf(leftId)).get(5, TimeUnit.SECONDS));

        // when
        sendMessage(senderId, roomId, CLIENT_MESSAGE_ID, "안녕");

        // then
        assertThat(leftEvents.messages.poll(1, TimeUnit.SECONDS)).isNull();
    }

    @Test
    void 한_회원의_모든_연결이_이벤트를_받는다() throws Exception {
        // given
        Long userId = saveUser();
        Long friendId = saveUser();
        Long roomId = createRoomJoinedBy(userId);
        ReceivedFrames firstTab = subscribeEvents(connect(tokenOf(userId)).get(5, TimeUnit.SECONDS));
        ReceivedFrames secondTab = subscribeEvents(connect(tokenOf(userId)).get(5, TimeUnit.SECONDS));

        // when
        roomService.join(roomId, friendId);

        // then
        assertThat(firstTab.messages.poll(5, TimeUnit.SECONDS)).containsEntry("type", "MEMBER_CHANGED");
        assertThat(secondTab.messages.poll(5, TimeUnit.SECONDS)).containsEntry("type", "MEMBER_CHANGED");
    }

    @Test
    void 방을_나가면_나간_회원은_방_나감을_받고_남은_회원은_멤버_변화를_받는다() throws Exception {
        // given
        Long stayerId = saveUser();
        Long leaverId = saveUser();
        Long roomId = createRoomJoinedBy(stayerId);
        roomService.join(roomId, leaverId);
        ReceivedFrames stayerEvents = subscribeEvents(connect(tokenOf(stayerId)).get(5, TimeUnit.SECONDS));
        ReceivedFrames leaverEvents = subscribeEvents(connect(tokenOf(leaverId)).get(5, TimeUnit.SECONDS));

        // when
        roomService.leave(roomId, leaverId);

        // then
        Map<String, Object> left = leaverEvents.messages.poll(5, TimeUnit.SECONDS);
        assertThat(left).containsEntry("type", "ROOM_LEFT");
        assertThat(roomIdOf(left)).isEqualTo(roomId);
        Map<String, Object> changed = stayerEvents.messages.poll(5, TimeUnit.SECONDS);
        assertThat(changed).containsEntry("type", "MEMBER_CHANGED");
        assertThat(roomIdOf(changed)).isEqualTo(roomId);
    }

    @Test
    void 토큰이_만료되면_수신만_하는_연결도_종료한다() throws Exception {
        // given
        Long userId = saveUser();
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenExpiringAt(userId, Instant.now().plusSeconds(2)), events)
                .get(5, TimeUnit.SECONDS);

        // when
        subscribeEvents(session);

        // then
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    @Test
    void 비밀번호를_변경하면_수신만_하는_연결도_즉시_종료한다() throws Exception {
        // given
        Long userId = saveVerifiedUser();
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeEvents(session);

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
        ConnectionEvents events = new ConnectionEvents();
        StompSession session = connect(tokenOf(userId), events).get(5, TimeUnit.SECONDS);
        subscribeEvents(session);

        // when
        accountWrites.delete(userId, EMAIL, 0L);

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(CommonErrorCode.UNAUTHENTICATED.getCode());
        assertThat(events.closed.get(5, TimeUnit.SECONDS)).isNotNull();
    }

    // 클라이언트처럼 RECEIPT를 받은 뒤에 이벤트를 만든다.
    private ReceivedFrames subscribeEvents(StompSession session) throws Exception {
        ReceivedFrames frames = new ReceivedFrames();
        StompHeaders headers = new StompHeaders();
        headers.setDestination(EVENT_QUEUE);
        headers.setReceipt(UUID.randomUUID().toString());
        CompletableFuture<Void> receipt = new CompletableFuture<>();
        session.subscribe(headers, frames).addReceiptTask(() -> receipt.complete(null));
        receipt.get(5, TimeUnit.SECONDS);
        return frames;
    }

    private HttpStatusCode sendMessage(Long senderId, Long roomId, String clientMessageId, String content) {
        return RestClient.create("http://localhost:" + port).post()
                .uri("/api/rooms/{roomId}/messages", roomId)
                .header("Authorization", "Bearer " + tokenOf(senderId))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("clientMessageId", clientMessageId, "content", content))
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> payloadOf(Map<String, Object> event) {
        return (Map<String, Object>) event.get("payload");
    }

    private Long roomIdOf(Map<String, Object> event) {
        return ((Number) payloadOf(event).get("roomId")).longValue();
    }

    private void increaseAuthVersion(Long userId) {
        transactionTemplate.executeWithoutResult(status -> entityManager
                .createQuery("UPDATE User u SET u.authVersion = u.authVersion + 1 WHERE u.id = :id")
                .setParameter("id", userId)
                .executeUpdate());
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
        clients.add(client);
        client.setMessageConverter(new JacksonJsonMessageConverter());
        // 클라이언트가 RECEIPT를 추적하려면 스케줄러가 있어야 한다. 하트비트는 끈다.
        client.setTaskScheduler(RECEIPT_SCHEDULER);
        client.setDefaultHeartbeat(new long[]{0, 0});
        StompHeaders headers = new StompHeaders();
        if (token != null) {
            headers.add("Authorization", "Bearer " + token);
        }
        CompletableFuture<StompSession> connection = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers, events);
        connections.add(connection);
        return connection;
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

    private Long createRoomJoinedBy(Long userId) {
        Long roomId = roomService.createForTrip();
        roomService.join(roomId, userId);
        return roomId;
    }

    private static ThreadPoolTaskScheduler receiptScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setDaemon(true);
        scheduler.setThreadNamePrefix("stomp-test-receipt-");
        scheduler.initialize();
        return scheduler;
    }

    // 테스트가 만든 연결을 모두 닫는다. 실패한 연결 시도는 닫을 세션이 없고, 아직 끝나지 않은 시도는 연결되는 대로 닫는다.
    private void closeConnections() {
        for (CompletableFuture<StompSession> connection : connections) {
            try {
                disconnect(connection.get(5, TimeUnit.SECONDS));
            } catch (ExecutionException exception) {
                // 연결이 거절됐다.
            } catch (TimeoutException exception) {
                connection.thenAccept(this::disconnect);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
        clients.forEach(WebSocketStompClient::stop);
    }

    private void disconnect(StompSession session) {
        if (session.isConnected()) {
            try {
                session.disconnect();
            } catch (MessageDeliveryException exception) {
                // 확인한 직후 서버가 먼저 닫았다.
            }
        }
    }

    private static class ReceivedFrames extends StompSessionHandlerAdapter {
        final BlockingQueue<Map<String, Object>> messages = new LinkedBlockingQueue<>();

        @Override
        public Type getPayloadType(StompHeaders headers) {
            return Map.class;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void handleFrame(StompHeaders headers, Object payload) {
            messages.add((Map<String, Object>) payload);
        }
    }

    private static class ConnectionEvents extends StompSessionHandlerAdapter {
        final CompletableFuture<Throwable> closed = new CompletableFuture<>();
        final CompletableFuture<StompHeaders> errorFrame = new CompletableFuture<>();
        final CompletableFuture<StompHeaders> connected = new CompletableFuture<>();

        @Override
        public void afterConnected(StompSession session, StompHeaders connectedHeaders) {
            connected.complete(connectedHeaders);
        }

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            errorFrame.complete(headers);
        }

        @Override
        public void handleTransportError(StompSession session, Throwable exception) {
            closed.complete(exception);
        }
    }
}
