package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.domain.event.LoginsInvalidated;
import com.daebangg.sayroam.global.logging.LogCapture;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.messaging.DefaultSimpUserRegistry;
import org.springframework.web.socket.messaging.SessionConnectedEvent;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class StompSessionRevokerTest {
    private static final Long USER_ID = 7L;
    private static final Long OTHER_USER_ID = 8L;
    private static final Instant EXPIRES_AT = Instant.parse("2026-11-10T10:00:00Z");

    private final DefaultSimpUserRegistry userRegistry = new DefaultSimpUserRegistry();
    private final List<Message<?>> sentFrames = new ArrayList<>();
    private final StompSessionRevoker revoker = new StompSessionRevoker(
            new StompSessionCloser((message, timeout) -> sentFrames.add(message), userRegistry));

    @Test
    void 로그인이_무효화되면_그_회원의_모든_세션을_종료한다() {
        // given
        connect("phone", USER_ID);
        connect("laptop", USER_ID);

        // when
        revoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID));

        // then
        assertThat(closedSessionIds()).containsExactlyInAnyOrder("phone", "laptop");
    }

    @Test
    void 로그인이_무효화되면_인증_오류_코드로_종료한다() {
        // given
        connect("phone", USER_ID);

        // when
        revoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID));

        // then
        assertThat(closeReasons()).containsExactly("UNAUTHENTICATED");
    }

    @Test
    void 다른_회원의_세션은_종료하지_않는다() {
        // given
        connect("mine", USER_ID);
        connect("others", OTHER_USER_ID);

        // when
        revoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID));

        // then
        assertThat(closedSessionIds()).containsExactly("mine");
    }

    @Test
    void 연결된_세션이_없으면_아무것도_하지_않는다() {
        // when
        revoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID));

        // then
        assertThat(sentFrames).isEmpty();
    }

    @Test
    void 세션_종료에_실패해도_예외를_전파하지_않는다() {
        // given
        StompSessionRevoker failingRevoker = new StompSessionRevoker(
                new StompSessionCloser((message, timeout) -> {
                    throw new IllegalStateException("closed channel");
                }, userRegistry));
        connect("phone", USER_ID);

        // when & then
        assertThatCode(() -> failingRevoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID)))
                .doesNotThrowAnyException();
    }

    @Test
    void 종료_실패_세션을_기록하고_나머지_세션도_처리한다() {
        connect("phone", USER_ID);
        connect("laptop", USER_ID);
        List<String> attempted = new ArrayList<>();
        StompSessionRevoker failingRevoker = new StompSessionRevoker(
                new StompSessionCloser((message, timeout) -> {
                    String sessionId = SimpMessageHeaderAccessor.getSessionId(message.getHeaders());
                    attempted.add(sessionId);
                    if (sessionId.equals("phone")) throw new IllegalStateException("private-channel-message");
                    return sentFrames.add(message);
                }, userRegistry));

        // 회원 단위 종료의 실패 처리는 StompSessionCloser가 맡는다.
        try (LogCapture capture = new LogCapture(StompSessionCloser.class)) {
            assertThatCode(() -> failingRevoker.onLoginsInvalidated(new LoginsInvalidated(USER_ID)))
                    .doesNotThrowAnyException();
            assertThat(attempted).containsExactlyInAnyOrder("phone", "laptop");
            assertThat(closedSessionIds()).containsExactly("laptop");
            assertThat(capture.events()).hasSize(1);
            assertThat(capture.events().getFirst().getKeyValuePairs().toString())
                    .contains("sessionId=\"phone\"", "UNAUTHENTICATED", "stomp_session_close_failed")
                    .doesNotContain("private-channel-message");
        }
    }

    private void connect(String sessionId, Long userId) {
        userRegistry.onApplicationEvent(new SessionConnectedEvent(this, sessionMessage(sessionId),
                new StompPrincipal(userId, 0L, EXPIRES_AT)));
    }

    private Message<byte[]> sessionMessage(String sessionId) {
        SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.create();
        accessor.setSessionId(sessionId);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }

    private List<String> closedSessionIds() {
        return sentFrames.stream()
                .map(frame -> SimpMessageHeaderAccessor.getSessionId(frame.getHeaders()))
                .toList();
    }

    private List<String> closeReasons() {
        return sentFrames.stream()
                .map(frame -> StompHeaderAccessor.wrap(frame).getMessage())
                .toList();
    }
}
