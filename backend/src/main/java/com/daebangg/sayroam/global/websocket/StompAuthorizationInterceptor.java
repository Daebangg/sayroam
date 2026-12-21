package com.daebangg.sayroam.global.websocket;

import org.jspecify.annotations.Nullable;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

// 웹소켓은 수신 전용이다. 구독은 개인 이벤트 큐 하나만 허용하고, 전송은 HTTP로 받으므로 SEND는 모두 거부한다.
@Component
public class StompAuthorizationInterceptor implements ChannelInterceptor {
    private static final String EVENT_QUEUE = "/user/queue/events";

    @Override
    public @Nullable Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        StompCommand command = accessor.getCommand();
        if (StompCommand.SUBSCRIBE.equals(command)) {
            authorizeSubscribe(accessor.getDestination());
        } else if (StompCommand.SEND.equals(command)) {
            throw new StompAccessDeniedException();
        }
        return message;
    }

    private void authorizeSubscribe(String destination) {
        if (!EVENT_QUEUE.equals(destination)) {
            throw new StompAccessDeniedException();
        }
    }
}
