package com.daebangg.sayroam.global.websocket;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

// STOMP 엔드포인트와 내장 브로커 설정
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    private static final long[] HEARTBEAT = {10_000, 10_000};

    private final StompAuthInterceptor stompAuthInterceptor;
    private final StompAuthorizationInterceptor stompAuthorizationInterceptor;
    private final StompErrorHandler stompErrorHandler;
    private final StompLoggingInterceptor stompLoggingInterceptor;
    private final TaskScheduler messageBrokerTaskScheduler;

    // 브로커 스케줄러는 이 설정을 읽는 쪽에서 만드는 빈이라 순환 참조를 피하려고 지연 주입한다.
    public WebSocketConfig(StompAuthInterceptor stompAuthInterceptor,
                           StompAuthorizationInterceptor stompAuthorizationInterceptor,
                           StompErrorHandler stompErrorHandler,
                           StompLoggingInterceptor stompLoggingInterceptor,
                           @Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler messageBrokerTaskScheduler) {
        this.stompAuthInterceptor = stompAuthInterceptor;
        this.stompAuthorizationInterceptor = stompAuthorizationInterceptor;
        this.stompErrorHandler = stompErrorHandler;
        this.stompLoggingInterceptor = stompLoggingInterceptor;
        this.messageBrokerTaskScheduler = messageBrokerTaskScheduler;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws");
        registry.setErrorHandler(stompErrorHandler);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/queue")
                .setHeartbeatValue(HEARTBEAT)
                .setTaskScheduler(messageBrokerTaskScheduler);
        registry.setPreservePublishOrder(true);
        registry.configureBrokerChannel().interceptors(new StompSubscribeReceiptInterceptor());
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(stompAuthInterceptor, stompAuthorizationInterceptor, stompLoggingInterceptor);
    }
}
