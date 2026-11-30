package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.auth.application.port.out.AccountLookup;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StompStoreFailureTest extends DatabaseIntegrationTest {
    private static final long USER_ID = 7L;

    @LocalServerPort
    int port;

    @MockitoBean
    AccountLookup accountLookup;

    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    @Test
    void CONNECT_중_저장소_장애면_일시_장애_코드를_전달한다() throws Exception {
        // given
        given(accountLookup.findActiveAccount(USER_ID)).willThrow(storeFailure());
        ConnectionEvents events = new ConnectionEvents();

        // when
        connect(events);

        // then
        StompHeaders error = events.errorFrame.get(5, TimeUnit.SECONDS);
        assertThat(error.getFirst("message")).isEqualTo(AuthErrorCode.AUTHENTICATION_UNAVAILABLE.getCode());
    }

    private CompletableFuture<StompSession> connect(ConnectionEvents events) {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + accessTokenIssuer.issue(USER_ID, 0).accessToken());
        return client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers, events);
    }

    private AuthException storeFailure() {
        return new AuthException(AuthErrorCode.AUTHENTICATION_UNAVAILABLE, new IllegalStateException("store down"));
    }

    private static class ConnectionEvents extends StompSessionHandlerAdapter {
        final CompletableFuture<StompHeaders> errorFrame = new CompletableFuture<>();

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            errorFrame.complete(headers);
        }
    }
}
