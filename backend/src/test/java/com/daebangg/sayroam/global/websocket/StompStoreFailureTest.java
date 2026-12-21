package com.daebangg.sayroam.global.websocket;

import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.auth.application.port.out.AccessTokenIssuer;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import org.junit.jupiter.api.AfterEach;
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
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StompStoreFailureTest extends DatabaseIntegrationTest {
    private static final long USER_ID = 7L;

    @LocalServerPort
    int port;

    @MockitoBean
    AuthQueryRepository accountLookup;

    @Autowired
    AccessTokenIssuer accessTokenIssuer;

    private final List<WebSocketStompClient> clients = new ArrayList<>();
    private final List<CompletableFuture<StompSession>> connections = new ArrayList<>();

    @AfterEach
    void cleanUp() {
        closeConnections();
    }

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
        clients.add(client);
        client.setMessageConverter(new JacksonJsonMessageConverter());
        StompHeaders headers = new StompHeaders();
        headers.add("Authorization", "Bearer " + accessTokenIssuer.issue(USER_ID, 0).accessToken());
        CompletableFuture<StompSession> connection = client.connectAsync("ws://localhost:" + port + "/ws", new WebSocketHttpHeaders(), headers, events);
        connections.add(connection);
        return connection;
    }

    private AuthException storeFailure() {
        return new AuthException(AuthErrorCode.AUTHENTICATION_UNAVAILABLE, new IllegalStateException("store down"));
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
            session.disconnect();
        }
    }

    private static class ConnectionEvents extends StompSessionHandlerAdapter {
        final CompletableFuture<StompHeaders> errorFrame = new CompletableFuture<>();

        @Override
        public void handleFrame(StompHeaders headers, Object payload) {
            errorFrame.complete(headers);
        }
    }
}
