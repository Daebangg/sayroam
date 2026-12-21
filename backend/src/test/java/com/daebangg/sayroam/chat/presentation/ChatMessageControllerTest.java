package com.daebangg.sayroam.chat.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshCookieProperties;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshTokenCookie;
import com.daebangg.sayroam.chat.application.dto.ChatMessageResult;
import com.daebangg.sayroam.chat.application.dto.ChatMessageSummaryResult;
import com.daebangg.sayroam.chat.application.service.ChatMessageService;
import com.daebangg.sayroam.chat.domain.error.ChatErrorCode;
import com.daebangg.sayroam.chat.presentation.controller.ChatMessageController;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.security.ActiveAccountJwtConverter;
import com.daebangg.sayroam.global.security.SecurityConfig;
import com.daebangg.sayroam.room.domain.error.RoomErrorCode;
import com.daebangg.sayroam.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChatMessageController.class)
@Import({SecurityConfig.class, RefreshTokenCookie.class})
@EnableConfigurationProperties(RefreshCookieProperties.class)
class ChatMessageControllerTest {
    private static final Long USER_ID = 1L;
    private static final Long ROOM_ID = 7L;
    private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 11, 7, 10, 0);
    private static final String CLIENT_MESSAGE_ID = "6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ChatMessageService chatMessageService;

    @MockitoBean
    JwtDecoder accessTokenDecoder;

    @MockitoBean
    ActiveAccountJwtConverter accountConverter;

    @Test
    void afterId_이후_메시지를_200으로_응답한다() throws Exception {
        // given
        ChatMessageResult message = new ChatMessageResult(101L, ROOM_ID, USER_ID, "client-id", "안녕", CREATED_AT);
        given(chatMessageService.findAfter(ROOM_ID, USER_ID, 100L, 50)).willReturn(List.of(message));

        // when & then
        mvc.perform(findAfterRequest().param("afterId", "100").param("size", "50").with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].messageId").value(101))
                .andExpect(jsonPath("$[0].roomId").value(ROOM_ID))
                .andExpect(jsonPath("$[0].senderId").value(USER_ID))
                .andExpect(jsonPath("$[0].clientMessageId").value("client-id"))
                .andExpect(jsonPath("$[0].content").value("안녕"))
                .andExpect(jsonPath("$[0].createdAt").value("2026-11-07T10:00:00Z"));
    }

    @Test
    void afterId와_size를_생략하면_처음부터_100개까지_조회한다() throws Exception {
        // given
        ChatMessageResult message = new ChatMessageResult(1L, ROOM_ID, USER_ID, "client-id", "안녕", CREATED_AT);
        given(chatMessageService.findAfter(ROOM_ID, USER_ID, 0L, 100)).willReturn(List.of(message));

        // when & then
        mvc.perform(findAfterRequest().with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].messageId").value(1));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101"})
    void 조회_개수가_범위를_벗어나면_400을_응답하고_조회하지_않는다(String size) throws Exception {
        // when & then
        mvc.perform(findAfterRequest().param("size", size).with(loggedIn()))
                .andExpect(status().isBadRequest());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 방_멤버가_아니면_403과_에러_코드를_응답한다() throws Exception {
        // given
        given(chatMessageService.findAfter(ROOM_ID, USER_ID, 0L, 100))
                .willThrow(new BusinessException(RoomErrorCode.ROOM_ACCESS_DENIED));

        // when & then
        mvc.perform(findAfterRequest().with(loggedIn()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void 로그인하지_않으면_401을_응답하고_조회하지_않는다() throws Exception {
        // when & then
        mvc.perform(findAfterRequest())
                .andExpect(status().isUnauthorized());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 안_읽은_개수를_조회하면_200과_개수와_기준_메시지_ID를_응답한다() throws Exception {
        // given
        given(chatMessageService.getSummary(ROOM_ID, USER_ID)).willReturn(new ChatMessageSummaryResult(3L, 10L));

        // when & then
        mvc.perform(summaryRequest().with(loggedIn()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(3))
                .andExpect(jsonPath("$.lastMessageId").value(10));
    }

    @Test
    void 방_멤버가_아니면_안_읽은_개수_조회에_403과_에러_코드를_응답한다() throws Exception {
        // given
        given(chatMessageService.getSummary(ROOM_ID, USER_ID))
                .willThrow(new BusinessException(RoomErrorCode.ROOM_ACCESS_DENIED));

        // when & then
        mvc.perform(summaryRequest().with(loggedIn()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void 로그인하지_않으면_안_읽은_개수_조회에_401을_응답한다() throws Exception {
        // when & then
        mvc.perform(summaryRequest())
                .andExpect(status().isUnauthorized());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 읽은_위치를_옮기면_204를_응답한다() throws Exception {
        // when & then
        mvc.perform(readPositionRequest("{\"lastReadMessageId\": 120}").with(loggedIn()))
                .andExpect(status().isNoContent());

        then(chatMessageService).should().advanceLastRead(ROOM_ID, USER_ID, 120L);
    }

    @Test
    void 읽은_메시지_ID가_없으면_400을_응답하고_옮기지_않는다() throws Exception {
        // when & then
        mvc.perform(readPositionRequest("{}").with(loggedIn()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void 읽은_메시지_ID가_양수가_아니면_400을_응답하고_옮기지_않는다(long lastReadMessageId) throws Exception {
        // when & then
        mvc.perform(readPositionRequest("{\"lastReadMessageId\": " + lastReadMessageId + "}").with(loggedIn()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 방에_없는_메시지면_404와_에러_코드를_응답한다() throws Exception {
        // given
        willThrow(new BusinessException(ChatErrorCode.CHAT_MESSAGE_NOT_FOUND))
                .given(chatMessageService).advanceLastRead(ROOM_ID, USER_ID, 120L);

        // when & then
        mvc.perform(readPositionRequest("{\"lastReadMessageId\": 120}").with(loggedIn()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("CHAT_MESSAGE_NOT_FOUND"));
    }

    @Test
    void 로그인하지_않으면_읽은_위치_기록에_401을_응답한다() throws Exception {
        // when & then
        mvc.perform(readPositionRequest("{\"lastReadMessageId\": 120}"))
                .andExpect(status().isUnauthorized());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 메시지를_보내면_201과_저장된_메시지를_응답한다() throws Exception {
        // given
        ChatMessageResult message = new ChatMessageResult(101L, ROOM_ID, USER_ID, CLIENT_MESSAGE_ID, "안녕", CREATED_AT);
        given(chatMessageService.send(ROOM_ID, USER_ID, CLIENT_MESSAGE_ID, "안녕")).willReturn(message);

        // when & then
        mvc.perform(sendRequest("{\"clientMessageId\": \"" + CLIENT_MESSAGE_ID + "\", \"content\": \"안녕\"}")
                        .with(loggedIn()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.messageId").value(101))
                .andExpect(jsonPath("$.roomId").value(ROOM_ID))
                .andExpect(jsonPath("$.senderId").value(USER_ID))
                .andExpect(jsonPath("$.clientMessageId").value(CLIENT_MESSAGE_ID))
                .andExpect(jsonPath("$.content").value("안녕"))
                .andExpect(jsonPath("$.createdAt").value("2026-11-07T10:00:00Z"));
    }

    @Test
    void 방_멤버가_아니면_메시지_전송에_403과_에러_코드를_응답한다() throws Exception {
        // given
        given(chatMessageService.send(ROOM_ID, USER_ID, CLIENT_MESSAGE_ID, "안녕"))
                .willThrow(new BusinessException(RoomErrorCode.ROOM_ACCESS_DENIED));

        // when & then
        mvc.perform(sendRequest("{\"clientMessageId\": \"" + CLIENT_MESSAGE_ID + "\", \"content\": \"안녕\"}")
                        .with(loggedIn()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROOM_ACCESS_DENIED"));
    }

    @Test
    void 메시지_내용이_비어_있으면_400과_에러_코드를_응답한다() throws Exception {
        // given
        given(chatMessageService.send(ROOM_ID, USER_ID, CLIENT_MESSAGE_ID, " "))
                .willThrow(new BusinessException(ChatErrorCode.CHAT_CONTENT_BLANK));

        // when & then
        mvc.perform(sendRequest("{\"clientMessageId\": \"" + CLIENT_MESSAGE_ID + "\", \"content\": \" \"}")
                        .with(loggedIn()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CHAT_CONTENT_BLANK"));
    }

    @Test
    void 요청_본문이_JSON이_아니면_400을_응답하고_저장하지_않는다() throws Exception {
        // when & then
        mvc.perform(sendRequest("not-json").with(loggedIn()))
                .andExpect(status().isBadRequest());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    @Test
    void 로그인하지_않으면_메시지_전송에_401을_응답하고_저장하지_않는다() throws Exception {
        // when & then
        mvc.perform(sendRequest("{\"clientMessageId\": \"" + CLIENT_MESSAGE_ID + "\", \"content\": \"안녕\"}"))
                .andExpect(status().isUnauthorized());

        then(chatMessageService).shouldHaveNoInteractions();
    }

    private MockHttpServletRequestBuilder sendRequest(String body) {
        return post("/api/rooms/{roomId}/messages", ROOM_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private MockHttpServletRequestBuilder findAfterRequest() {
        return get("/api/rooms/{roomId}/messages", ROOM_ID);
    }

    private MockHttpServletRequestBuilder readPositionRequest(String body) {
        return patch("/api/rooms/{roomId}/read-position", ROOM_ID)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }

    private MockHttpServletRequestBuilder summaryRequest() {
        return get("/api/rooms/{roomId}/messages/summary", ROOM_ID);
    }

    private RequestPostProcessor loggedIn() {
        AuthenticatedAccount account = new AuthenticatedAccount(USER_ID, "user@example.com", "회원", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
