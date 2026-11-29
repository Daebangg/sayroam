package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.application.service.AccountAuthenticationService;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.global.security.ActiveAccountJwtConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.security.oauth2.jwt.JwtDecoder;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;

class StompAuthInterceptorTest {
    private final AccountAuthenticationService accountAuthenticationService = mock(AccountAuthenticationService.class);
    private final StompAuthInterceptor interceptor = new StompAuthInterceptor(mock(JwtDecoder.class),
            mock(ActiveAccountJwtConverter.class), accountAuthenticationService);

    // 종료 예약이 실행되기 직전에 도착한 프레임도 만료 토큰이면 거부한다.
    @ParameterizedTest
    @CsvSource({"SEND, /app/rooms/1/messages", "SUBSCRIBE, /topic/rooms/1"})
    void 토큰이_만료된_연결의_프레임은_거부한다(StompCommand command, String destination) {
        // given
        StompPrincipal expired = new StompPrincipal(7L, 0L, Instant.now().minusSeconds(1));

        // when & then
        assertThatThrownBy(() -> interceptor.preSend(frame(command, destination, expired), mock(MessageChannel.class)))
                .isInstanceOf(StompAuthenticationException.class);
    }

    // CONNECT에서 계정 확인이 실패할 때와 같은 인증 실패로 끊는다.
    @Test
    void 연결_뒤_자격이_무효가_되면_구독을_인증_실패로_거부한다() {
        // given
        StompPrincipal principal = new StompPrincipal(7L, 0L, Instant.now().plusSeconds(60));
        willThrow(new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED))
                .given(accountAuthenticationService).ensureActive(7L, 0L);

        // when & then
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/topic/rooms/1", principal),
                mock(MessageChannel.class)))
                .isInstanceOf(StompAuthenticationException.class);
    }

    // 저장소 장애는 토큰 문제가 아니므로 인증 실패로 바꾸지 않는다.
    @Test
    void 계정_확인_저장소_장애는_인증_실패로_바꾸지_않는다() {
        // given
        StompPrincipal principal = new StompPrincipal(7L, 0L, Instant.now().plusSeconds(60));
        willThrow(new AuthException(AuthErrorCode.AUTHENTICATION_UNAVAILABLE))
                .given(accountAuthenticationService).ensureActive(7L, 0L);

        // when & then
        assertThatThrownBy(() -> interceptor.preSend(frame(StompCommand.SUBSCRIBE, "/topic/rooms/1", principal),
                mock(MessageChannel.class)))
                .isInstanceOf(AuthException.class)
                .extracting(exception -> ((AuthException) exception).getErrorCode())
                .isEqualTo(AuthErrorCode.AUTHENTICATION_UNAVAILABLE);
    }

    private Message<byte[]> frame(StompCommand command, String destination, StompPrincipal principal) {
        StompHeaderAccessor accessor = StompHeaderAccessor.create(command);
        accessor.setDestination(destination);
        accessor.setUser(principal);
        accessor.setLeaveMutable(true);
        return MessageBuilder.createMessage(new byte[0], accessor.getMessageHeaders());
    }
}
