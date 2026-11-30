package com.daebangg.sayroam.chat.presentation.dto;

import io.swagger.v3.oas.annotations.media.Schema;

// 형식·길이 검증은 메시지 도메인이 맡는다.
@Schema(requiredProperties = {"clientMessageId", "content"})
public record ChatMessageRequest(
        @Schema(description = "클라이언트가 만든 UUID. 재시도할 때 같은 값을 보낸다",
                example = "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10") String clientMessageId,
        @Schema(description = "메시지 본문. 공백만으로는 보낼 수 없고 500자 이하", example = "안녕", maxLength = 500)
        String content) {
}
