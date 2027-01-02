package com.daebangg.sayroam.global.logging;

import org.slf4j.MDC;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 요청·작업 범위에 허용한 식별자만 설치하고, 종료 시 실행 스레드의 원래 상태를 복구한다. */
public final class LogContext implements AutoCloseable {
    private final Map<String, String> previous;

    private LogContext(Map<String, String> context) {
        previous = MDC.getCopyOfContextMap();
        MDC.setContextMap(context);
    }

    public static LogContext request(String requestId) {
        return new LogContext(Map.of("requestId", requestId));
    }

    public static LogContext task(String requestId) {
        Map<String, String> context = new HashMap<>();
        context.put("taskId", UUID.randomUUID().toString());
        if (requestId != null) context.put("requestId", requestId);
        return new LogContext(context);
    }

    @Override
    public void close() {
        if (previous == null) MDC.clear();
        else MDC.setContextMap(previous);
    }
}
