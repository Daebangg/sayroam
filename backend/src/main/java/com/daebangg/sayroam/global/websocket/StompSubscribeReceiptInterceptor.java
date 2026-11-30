package com.daebangg.sayroam.global.websocket;

import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageType;
import org.springframework.messaging.simp.broker.SimpleBrokerMessageHandler;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ExecutorChannelInterceptor;
import org.springframework.messaging.support.MessageBuilder;

class StompSubscribeReceiptInterceptor implements ExecutorChannelInterceptor {
    private static final String RECEIPT_HEADER = "receipt";
    private static final byte[] EMPTY_PAYLOAD = new byte[0];

    @Override
    public void afterMessageHandled(Message<?> message, MessageChannel channel, MessageHandler handler, Exception ex) {
        if (ex != null || !(handler instanceof SimpleBrokerMessageHandler broker)) {
            return;
        }
        SimpMessageHeaderAccessor accessor = SimpMessageHeaderAccessor.wrap(message);
        String receiptId = accessor.getFirstNativeHeader(RECEIPT_HEADER);
        if (!SimpMessageType.SUBSCRIBE.equals(accessor.getMessageType()) || receiptId == null) {
            return;
        }
        if (!registeredBy(broker, accessor.getDestination())) {
            return;
        }
        StompHeaderAccessor receipt = StompHeaderAccessor.create(StompCommand.RECEIPT);
        receipt.setSessionId(accessor.getSessionId());
        receipt.setReceiptId(receiptId);
        receipt.setLeaveMutable(true);
        broker.getClientOutboundChannel().send(MessageBuilder.createMessage(EMPTY_PAYLOAD, receipt.getMessageHeaders()));
    }

    private boolean registeredBy(SimpleBrokerMessageHandler broker, String destination) {
        return destination != null && broker.getDestinationPrefixes().stream().anyMatch(destination::startsWith);
    }
}
