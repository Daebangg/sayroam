package com.daebangg.sayroam.recruitment.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.notification.application.dto.NotificationListQuery;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentChatService;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Gender;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@TestPropertySource(properties = "app.recruitment.enabled=true")
@Transactional
class RecruitmentChatServiceTest extends DatabaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserJpaRepository users;
    @Autowired DestinationJpaRepository destinations;
    @Autowired RecruitmentService recruitments;
    @Autowired RecruitmentChatService chats;
    @Autowired RoomService rooms;
    @Autowired NotificationService notifications;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
    private long host;
    private long guest;
    private long postId;

    @BeforeEach
    void createPost() {
        host = user("방장", Gender.MALE, 28);
        guest = user("문의자", Gender.FEMALE, 25);
        long destination = destinations.findActiveByName("제주").getFirst().getId();
        postId = recruitments.create(host, new SaveRecruitmentCommand(destination,
                today.plusDays(3), today.plusDays(5), 2, 20, 30, Gender.FEMALE, "제주", "같이 가요",
                Map.of("planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4)))
                .recruitment().recruitmentId();
    }

    @Test
    void 새_대화만_방장에게_알리고_자진_퇴장하면_같은_방에_재입장한다() throws Exception {
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(guest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewerIsHost").value(false))
                .andExpect(jsonPath("$.participation").value("NONE"))
                .andExpect(jsonPath("$.recruitment.memberCount").value(1));
        long roomId = recruitments.find(guest, postId).roomId();
        assertThat(chats.open(guest, postId).roomId()).isEqualTo(roomId);
        rooms.leave(roomId, guest);
        flush();
        assertThat(recruitments.find(guest, postId).roomId()).isNull();
        assertThat(chats.open(guest, postId).roomId()).isEqualTo(roomId);
        flush();
        assertThat(rooms.findJoinedUserIds(roomId)).containsExactlyInAnyOrder(host, guest);
        assertThat(notifications.findAll(new NotificationListQuery(host, null, 20, false)))
                .singleElement().satisfies(alert -> {
                    assertThat(alert.type()).isEqualTo(NotificationType.RECRUITMENT_CHAT_OPENED);
                    assertThat(alert.targetType()).isEqualTo(NotificationTargetType.RECRUITMENT_CHAT);
                    assertThat(alert.targetId()).isEqualTo(roomId);
                });
    }

    @Test
    void 나이와_성별이_맞지_않거나_본인_글이면_방을_만들지_않는다() throws Exception {
        long older = user("연령초과", Gender.FEMALE, 31);
        long male = user("남성", Gender.MALE, 25);
        assertThatThrownBy(() -> chats.open(older, postId)).isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(RecruitmentErrorCode.RECRUITMENT_CHAT_AGE_MISMATCH);
        assertThatThrownBy(() -> chats.open(male, postId)).isInstanceOf(BusinessException.class)
                .extracting("errorCode").isEqualTo(RecruitmentErrorCode.RECRUITMENT_CHAT_GENDER_MISMATCH);
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(host)))
                .andExpect(status().isForbidden());
        assertThat(rooms.findRoomIds(host)).isEmpty();
    }

    @Test
    void 당사자만_문의자의_최신_신청을_조회하고_문의자는_내보낼_수_없다() throws Exception {
        long roomId = chats.open(guest, postId).roomId();
        jdbc.update("insert into recruitment_application (room_id, status) values (?, 'WITHDRAWN'), (?, 'PENDING')",
                roomId, roomId);
        for (long viewer : List.of(host, guest)) {
            mvc.perform(get("/api/recruitment-chats/{roomId}", roomId).with(as(viewer)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.viewerIsHost").value(viewer == host))
                    .andExpect(jsonPath("$.participation").value("PENDING"))
                    .andExpect(jsonPath("$.application.status").value("PENDING"))
                    .andExpect(jsonPath("$.application.applicant.userId").value(guest));
        }
        mvc.perform(get("/api/recruitment-chats/{roomId}", roomId).with(as(user("외부인", Gender.FEMALE, 26))))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/recruitment-chats/{roomId}/guest", roomId).with(as(guest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 방장이_대화에서_내보내도_모집_멤버는_유지되고_채팅_복귀는_차단된다() throws Exception {
        long roomId = chats.open(guest, postId).roomId();
        recruitments.addMember(host, postId, guest);
        flush();
        assertThat(chats.open(guest, postId).roomId()).isEqualTo(roomId);
        mvc.perform(delete("/api/recruitment-chats/{roomId}/guest", roomId).with(as(host)))
                .andExpect(status().isNoContent());
        flush();
        RecruitmentDetailResult detail = recruitments.find(guest, postId);
        assertThat(detail.participation()).isEqualTo(RecruitmentDetailResult.Participation.MEMBER);
        assertThat(detail.roomId()).isNull();
        assertThat(rooms.findJoinedUserIds(roomId)).containsExactly(host);
        mvc.perform(get("/api/recruitment-chats/{roomId}", roomId).with(as(guest)))
                .andExpect(status().isForbidden());
        assertThatThrownBy(() -> rooms.join(roomId, guest)).isInstanceOf(BusinessException.class);
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(guest)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 정원이_차면_신규_대화와_자진_퇴장자의_재입장을_막는다() throws Exception {
        long roomId = chats.open(guest, postId).roomId();
        rooms.leave(roomId, guest);
        recruitments.addMember(host, postId, user("동행", Gender.FEMALE, 25));
        flush();
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(guest)))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(user("신규", Gender.FEMALE, 23))))
                .andExpect(status().isConflict());
    }

    @Test
    void 기간_만료_후에는_기존_대화에서_신청_만료를_확인하고_새_대화는_막는다() throws Exception {
        long roomId = chats.open(guest, postId).roomId();
        jdbc.update("insert into recruitment_application (room_id, status) values (?, 'PENDING')", roomId);
        jdbc.update("update recruitment set start_date = ?, end_date = ? where id = ?",
                today.minusDays(4), today.minusDays(1), postId);
        flush();
        mvc.perform(get("/api/recruitment-chats/{roomId}", roomId).with(as(host)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participation").value("NONE"))
                .andExpect(jsonPath("$.application.status").value("EXPIRED"));
        mvc.perform(post("/api/recruitments/{id}/chat", postId).with(as(user("신규", Gender.FEMALE, 23))))
                .andExpect(status().isConflict());
    }

    @Test
    void 다른_종류의_방과_삭제된_글의_모집_정보는_제공하지_않는다() throws Exception {
        long tripRoom = rooms.createForTrip();
        rooms.join(tripRoom, host);
        long roomId = chats.open(guest, postId).roomId();
        recruitments.delete(host, postId);
        flush();
        for (long id : List.of(tripRoom, roomId)) {
            mvc.perform(get("/api/recruitment-chats/{roomId}", id).with(as(host)))
                    .andExpect(status().isNotFound());
        }
    }

    private void flush() {
        entityManager.flush();
        entityManager.clear();
    }

    private long user(String nickname, Gender gender, int age) {
        User user = User.builder().nickname(nickname).gender(gender).role(Role.USER).build();
        user.changeBirthDate(today.minusYears(age), today);
        return users.save(user).getId();
    }

    private RequestPostProcessor as(long userId) {
        var account = new AuthenticatedAccount(userId, "user@example.com", "회원", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
