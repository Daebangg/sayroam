package com.daebangg.sayroam.recruitment.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.chat.application.dto.ChatMessageResult;
import com.daebangg.sayroam.chat.application.service.ChatMessageService;
import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.notification.application.dto.NotificationListQuery;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentSummaryResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentApplicationService;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentChatService;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication.Decision;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication.Status;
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
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Transactional
class RecruitmentApplicationServiceTest extends DatabaseIntegrationTest {
    private static final String APPLICATIONS = "/api/recruitments/{recruitmentId}/applications";
    private static final String APPLICATION = "/api/recruitment-applications/{id}";

    @Autowired MockMvc mvc;
    @Autowired UserJpaRepository userRepository;
    @Autowired DestinationJpaRepository destinationRepository;
    @Autowired RecruitmentService recruitmentService;
    @Autowired RecruitmentChatService recruitmentChatService;
    @Autowired RecruitmentApplicationService applicationService;
    @Autowired RoomService roomService;
    @Autowired ChatMessageService chatMessageService;
    @Autowired NotificationService notificationService;
    @Autowired EntityManager entityManager;
    @Autowired JdbcTemplate jdbc;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
    private long host;
    private long guest;
    private long other;
    private long postId;
    private long roomId;

    @BeforeEach
    void setUp() {
        host = user("방장");
        guest = user("신청자");
        other = user("다른 회원");
        postId = recruitmentService.create(host, command(3, 2)).recruitment().recruitmentId();
        roomId = recruitmentChatService.open(guest, postId).roomId();
    }

    @Test
    void 신청과_수락을_알리고_멤버_추가와_정원_마감을_함께_처리한다() throws Exception {
        mvc.perform(post(APPLICATIONS, postId).with(as(guest)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));
        long id = applicationService.findMine(guest).getFirst().applicationId();
        assertAlert(host, id, NotificationType.RECRUITMENT_APPLIED);
        mvc.perform(get(APPLICATIONS, postId).with(as(host)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].applicant.userId").value(guest));
        mvc.perform(get(APPLICATION, id).with(as(guest)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.roomId").value(roomId));
        mvc.perform(patch(APPLICATION, id).with(as(host)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACCEPTED"));
        flush();
        assertAlert(guest, id, NotificationType.RECRUITMENT_ACCEPTED);
        assertThat(recruitmentService.find(guest, postId).recruitment().status())
                .isEqualTo(RecruitmentSummaryResult.Status.CLOSED);
        assertThat(recruitmentChatService.find(host, roomId).participation())
                .isEqualTo(RecruitmentDetailResult.Participation.MEMBER);
        assertThat(recruitmentService.findMembersForHost(host, postId)).singleElement()
                .satisfies(member -> assertThat(member.member().userId()).isEqualTo(guest));
        mvc.perform(delete(APPLICATION, id).with(as(guest))).andExpect(status().isConflict());
        mvc.perform(post(APPLICATIONS, postId).with(as(guest))).andExpect(status().isConflict());
    }

    @Test
    void 참여_신청은_해당_대화에만_신청자의_메시지로_한_번_남는다() throws Exception {
        long otherRoom = recruitmentChatService.open(other, postId).roomId();
        var applied = applicationService.apply(guest, postId, false);
        mvc.perform(post(APPLICATIONS, postId).with(as(guest))).andExpect(status().isConflict());
        flush();

        var messages = chatMessageService.findAfter(roomId, host, 0L, 10);
        assertThat(messages).singleElement().satisfies(message -> {
            assertThat(message.senderId()).isEqualTo(guest);
            assertThat(message.messageId()).isEqualTo(applied.messageId());
            assertThat(message.content()).isEqualTo("동행 참여 신청");
        });
        assertThat(recruitmentChatService.find(host, roomId).application().messageId()).isEqualTo(applied.messageId());
        assertThat(chatMessageService.findAfter(roomId, guest, 0L, 10)).isEqualTo(messages);
        assertThat(chatMessageService.findAfter(otherRoom, host, 0L, 10)).isEmpty();
    }

    @Test
    void 수락은_신청과_일반_대화_다음에_방장_메시지로_한_번만_남는다() throws Exception {
        var request = applicationService.apply(guest, postId, false);
        var reply = chatMessageService.send(roomId, host, UUID.randomUUID().toString(), "좋아요!");
        var accepted = applicationService.respond(host, request.applicationId(), Decision.ACCEPTED);
        assertThat(accepted.messageId()).isEqualTo(request.messageId());
        mvc.perform(patch(APPLICATION, request.applicationId()).with(as(host)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}")).andExpect(status().isConflict());
        flush();

        var messages = chatMessageService.findAfter(roomId, guest, 0L, 10);
        assertThat(messages).extracting(ChatMessageResult::content)
                .containsExactly("동행 참여 신청", "좋아요!", "신청자님이 동행에 참여했어요.");
        assertThat(messages.getLast().senderId()).isEqualTo(host);
        assertThat(accepted.outcomeMessageId()).isEqualTo(messages.getLast().messageId());
        assertThat(messages.getLast().messageId()).isGreaterThan(reply.messageId());
        assertThat(chatMessageService.findAfter(roomId, host, 0L, 10)).isEqualTo(messages);
    }

    @Test
    void 채팅방을_나간_뒤에도_신청을_철회하되_퇴장한_방에는_메시지를_남기지_않는다() {
        var request = applicationService.apply(guest, postId, false);
        roomService.leave(roomId, guest);
        flush();
        assertThat(applicationService.withdraw(guest, request.applicationId()).status()).isEqualTo(Status.WITHDRAWN);
        assertThat(chatMessageService.findAfter(roomId, host, 0L, 10)).hasSize(1);
    }

    @Test
    void 철회_후_재신청은_새_이력으로_남고_거절은_멤버로_추가하지_않는다() throws Exception {
        long first = applicationService.apply(guest, postId, false).applicationId();
        mvc.perform(delete(APPLICATION, first).with(as(guest)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("WITHDRAWN"));
        long second = applicationService.apply(guest, postId, false).applicationId();
        assertThat(second).isNotEqualTo(first);
        assertThat(applicationService.find(host, first).messageId())
                .isNotEqualTo(applicationService.find(host, second).messageId());
        assertThat(applicationService.respond(host, second, Decision.REJECTED).status()).isEqualTo(Status.REJECTED);
        assertAlert(guest, second, NotificationType.RECRUITMENT_REJECTED);
        flush();
        var messages = chatMessageService.findAfter(roomId, guest, 0L, 10);
        assertThat(messages).extracting(ChatMessageResult::content)
                .containsExactly("동행 참여 신청", "참여 신청을 취소했어요.", "동행 참여 신청", "참여 신청이 거절됐어요.");
        assertThat(messages).extracting(ChatMessageResult::senderId).containsExactly(guest, guest, guest, host);
        assertThat(applicationService.find(host, first).outcomeMessageId()).isEqualTo(messages.get(1).messageId());
        assertThat(recruitmentChatService.find(guest, roomId).application().outcomeMessageId())
                .isEqualTo(messages.getLast().messageId());
        assertThat(chatMessageService.findAfter(roomId, host, 0L, 10)).isEqualTo(messages);
        mvc.perform(get("/api/recruitment-applications/me").with(as(guest)))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("REJECTED"))
                .andExpect(jsonPath("$[1].status").value("WITHDRAWN"));
        assertThat(recruitmentService.findMembersForHost(host, postId)).isEmpty();
        assertThat(applicationService.findMine(other)).isEmpty();
        assertThatThrownBy(() -> applicationService.respond(host, first, Decision.ACCEPTED))
                .isInstanceOf(BusinessException.class).extracting("errorCode")
                .isEqualTo(RecruitmentErrorCode.RECRUITMENT_APPLICATION_NOT_PENDING);
    }

    @Test
    void 중복과_다른_사람의_신청_조회_및_처리를_차단한다() throws Exception {
        long id = applicationService.apply(guest, postId, false).applicationId();
        mvc.perform(post(APPLICATIONS, postId).with(as(guest))).andExpect(status().isConflict());
        mvc.perform(post(APPLICATIONS, postId).with(as(host))).andExpect(status().isForbidden());
        mvc.perform(post(APPLICATIONS, postId).with(as(other))).andExpect(status().isForbidden());
        mvc.perform(get(APPLICATION, id).with(as(other))).andExpect(status().isNotFound());
        mvc.perform(get(APPLICATIONS, postId).with(as(guest))).andExpect(status().isForbidden());
        mvc.perform(delete(APPLICATION, id).with(as(host))).andExpect(status().isNotFound());
        mvc.perform(patch(APPLICATION, id).with(as(guest)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACCEPTED\"}")).andExpect(status().isForbidden());
        mvc.perform(patch(APPLICATION, id).with(as(host)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PENDING\"}")).andExpect(status().isBadRequest());
        assertThat(applicationService.find(host, id).status()).isEqualTo(Status.PENDING);
    }

    @Test
    void 모집글에서_바로_신청하면_대화방과_신청_메시지를_만들고_신청_알림만_보낸다() throws Exception {
        mvc.perform(post(APPLICATIONS, postId).param("fromPost", "true").with(as(other)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roomId").isNumber())
                .andExpect(jsonPath("$.messageId").isNumber());
        flush();
        var application = applicationService.findMine(other).getFirst();
        assertThat(chatMessageService.findAfter(application.roomId(), host, 0L, 10))
                .extracting(ChatMessageResult::messageId).containsExactly(application.messageId());
        assertThat(notificationService.findAll(new NotificationListQuery(host, null, 20, false)))
                .extracting(alert -> alert.type()).containsExactly(NotificationType.RECRUITMENT_APPLIED,
                        NotificationType.RECRUITMENT_CHAT_OPENED);
        assertAlert(host, application.applicationId(), NotificationType.RECRUITMENT_APPLIED);
        assertThat(recruitmentChatService.open(other, postId).roomId()).isEqualTo(application.roomId());
    }

    @Test
    void 자진_퇴장_후_직접_신청하면_기존_방에_재입장하고_개설_알림을_반복하지_않는다() throws Exception {
        roomService.leave(roomId, guest);
        flush();
        mvc.perform(post(APPLICATIONS, postId).param("fromPost", "true").with(as(guest)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.roomId").value(roomId));
        assertThat(roomService.findJoinedUserIds(roomId)).containsExactlyInAnyOrder(host, guest);
        assertThat(notificationService.getSummary(host).totalCount()).isEqualTo(2);
    }

    @Test
    void 기존_대화는_유지하되_채팅과_모집글에서_신청할_때_현재_조건을_검사한다() throws Exception {
        recruitmentService.update(host, postId, restricted());
        flush();
        mvc.perform(post(APPLICATIONS, postId).with(as(guest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_CHAT_AGE_MISMATCH"));
        jdbc.update("update users set birth_date = ?, gender = 'MALE' where id = ?", today.minusYears(25), guest);
        mvc.perform(post(APPLICATIONS, postId).param("fromPost", "true").with(as(guest)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_CHAT_GENDER_MISMATCH"));
        assertThat(applicationService.findMine(guest)).isEmpty();
        assertThat(notificationService.getSummary(host).totalCount()).isOne();
        assertThat(recruitmentChatService.open(guest, postId).roomId()).isEqualTo(roomId);
        assertThat(chatMessageService.findAfter(roomId, guest, 0L, 10)).isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void 수락_시_현재_프로필이_조건과_다르면_대기_상태로_남고_거절과_철회가_가능하다() throws Exception {
        try {
            recruitmentService.update(host, postId, restricted());
            jdbc.update("update users set birth_date = ?, gender = 'FEMALE' where id = ?", today.minusYears(25), guest);
            long id = applicationService.apply(guest, postId, false).applicationId();
            jdbc.update("update users set birth_date = ? where id = ?", today.minusYears(24), guest);
            mvc.perform(patch(APPLICATION, id).with(as(host)).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"ACCEPTED\"}"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("RECRUITMENT_CHAT_AGE_MISMATCH"));
            assertThat(applicationService.find(guest, id).status()).isEqualTo(Status.PENDING);
            assertThat(recruitmentService.findMembersForHost(host, postId)).isEmpty();
            assertThat(chatMessageService.findAfter(roomId, guest, 0L, 10)).hasSize(1);
            assertThat(notificationService.getSummary(guest).totalCount()).isZero();
            assertThat(applicationService.respond(host, id, Decision.REJECTED).status()).isEqualTo(Status.REJECTED);

            jdbc.update("update users set birth_date = ? where id = ?", today.minusYears(25), guest);
            long retry = applicationService.apply(guest, postId, true).applicationId();
            jdbc.update("update users set gender = null where id = ?", guest);
            assertThatThrownBy(() -> applicationService.respond(host, retry, Decision.ACCEPTED))
                    .isInstanceOfSatisfying(BusinessException.class, exception -> assertThat(exception.getErrorCode())
                            .isEqualTo(RecruitmentErrorCode.RECRUITMENT_CHAT_GENDER_MISMATCH));
            assertThat(applicationService.withdraw(guest, retry).status()).isEqualTo(Status.WITHDRAWN);
        } finally {
            cleanup(roomId);
        }
    }

    @Test
    void 나이와_성별_조건을_바꾸면_기존_멤버는_유지하고_대기자에게만_취소를_알린다() {
        recruitmentService.update(host, postId, command(3, 3));
        long accepted = applicationService.apply(guest, postId, false).applicationId();
        applicationService.respond(host, accepted, Decision.ACCEPTED);
        long pending = applicationService.apply(other, postId, true).applicationId();
        recruitmentService.update(host, postId, restricted());
        flush();
        assertThat(applicationService.find(guest, accepted).status()).isEqualTo(Status.ACCEPTED);
        assertThat(recruitmentService.findMembersForHost(host, postId)).singleElement()
                .satisfies(member -> assertThat(member.member().userId()).isEqualTo(guest));
        assertThat(applicationService.find(other, pending).status()).isEqualTo(Status.CONDITIONS_CHANGED);
        assertAlert(other, pending, NotificationType.RECRUITMENT_PLAN_CHANGED);
        assertThat(notificationService.getSummary(guest).totalCount()).isOne();
    }

    private SaveRecruitmentCommand restricted() {
        var base = command(3, 3);
        return new SaveRecruitmentCommand(base.destinationId(), base.startDate(), base.endDate(),
                base.capacity(), 25, 29, Gender.FEMALE, base.title(), base.description(), base.travelStyle());
    }

    @Test
    void 직접_신청은_채팅_조건이_맞지_않으면_방과_알림을_남기지_않는다() throws Exception {
        var base = command(3, 2);
        var restricted = new SaveRecruitmentCommand(base.destinationId(), base.startDate(), base.endDate(),
                base.capacity(), 20, 30, null, base.title(), base.description(), base.travelStyle());
        long id = recruitmentService.create(host, restricted).recruitment().recruitmentId();
        mvc.perform(post(APPLICATIONS, id).param("fromPost", "true").with(as(other)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("RECRUITMENT_CHAT_AGE_MISMATCH"));
        assertThat(roomService.findRoomIds(other)).isEmpty();
        assertThat(notificationService.getSummary(host).totalCount()).isOne();
    }

    @Test
    void 직접_신청으로_채팅_강퇴를_우회할_수_없다() throws Exception {
        recruitmentChatService.kick(host, roomId);
        flush();
        mvc.perform(post(APPLICATIONS, postId).param("fromPost", "true").with(as(guest)))
                .andExpect(status().isForbidden());
        assertThat(applicationService.findMine(guest)).isEmpty();
    }

    @Test
    void 신청_API는_모집글_ID만_경로로_받는다() throws Exception {
        String path = "$.paths['/api/recruitments/{recruitmentId}/applications']";
        var response = mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(path + ".post.operationId").value("applyForRecruitment"))
                .andExpect(jsonPath(path + ".post.parameters[0].name").value("recruitmentId"))
                .andExpect(jsonPath(path + ".post.requestBody").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/recruitment-chats/{roomId}/applications']").doesNotExist())
                .andExpect(jsonPath("$.components.schemas.RecruitmentApplicationResponse.properties.messageId").exists())
                .andExpect(jsonPath("$.components.schemas.RecruitmentApplicationResponse.properties.outcomeMessageId").exists())
                .andReturn().getResponse();
        var output = java.nio.file.Path.of("build/openapi/recruitment.json");
        java.nio.file.Files.createDirectories(output.getParent());
        java.nio.file.Files.write(output, response.getContentAsByteArray());
    }

    @Test
    void 다른_글의_채팅방만_있으면_새_방을_만들거나_신청하지_않는다() throws Exception {
        long anotherPost = recruitmentService.create(host, command(5, 2)).recruitment().recruitmentId();
        mvc.perform(post(APPLICATIONS, anotherPost).with(as(guest))).andExpect(status().isForbidden());
        assertThat(roomService.findRoomIds(guest)).containsExactly(roomId);
        assertThat(applicationService.findMine(guest)).isEmpty();
    }

    @Test
    void 같은_글에_여러_문의자가_있어도_신청자의_대화방에만_연결한다() throws Exception {
        long otherRoom = recruitmentChatService.open(other, postId).roomId();
        mvc.perform(get("/api/recruitment-chats/{roomId}", otherRoom).with(as(other)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recruitment.recruitmentId").value(postId));
        mvc.perform(post(APPLICATIONS, postId).with(as(other)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recruitmentId").value(postId))
                .andExpect(jsonPath("$.roomId").value(otherRoom))
                .andExpect(jsonPath("$.applicant.userId").value(other));
        assertThat(recruitmentChatService.find(host, roomId).application()).isNull();
        assertThat(recruitmentChatService.find(host, otherRoom).application()).isNotNull();
    }

    @Test
    void 채팅방에서_나간_회원은_신청할_수_없다() throws Exception {
        roomService.leave(roomId, guest);
        flush();
        mvc.perform(post(APPLICATIONS, postId).with(as(guest))).andExpect(status().isForbidden());
        assertThat(roomService.findJoinedUserIds(roomId)).containsExactly(host);
        assertThat(applicationService.findMine(guest)).isEmpty();
    }

    @Test
    void 자진_탈퇴는_다시_신청할_수_있지만_모집에서_내보낸_회원은_막는다() throws Exception {
        long first = applicationService.apply(guest, postId, false).applicationId();
        applicationService.respond(host, first, Decision.ACCEPTED);
        recruitmentService.leave(guest, postId);
        flush();
        long second = applicationService.apply(guest, postId, false).applicationId();
        applicationService.respond(host, second, Decision.ACCEPTED);
        recruitmentService.removeMember(host, postId, guest);
        flush();
        mvc.perform(post(APPLICATIONS, postId).with(as(guest))).andExpect(status().isForbidden());
    }

    @Test
    void 기간이_변경되면_대기_신청만_취소하고_새로_신청할_수_있다() {
        long id = applicationService.apply(guest, postId, false).applicationId();
        recruitmentService.update(host, postId, command(3, 3));
        assertThat(applicationService.find(guest, id).status()).isEqualTo(Status.PENDING);
        recruitmentService.update(host, postId, command(4, 3));
        flush();
        assertThat(applicationService.find(guest, id).status()).isEqualTo(Status.CONDITIONS_CHANGED);
        assertAlert(guest, id, NotificationType.RECRUITMENT_PLAN_CHANGED);
        assertThat(recruitmentChatService.find(host, roomId).participation())
                .isEqualTo(RecruitmentDetailResult.Participation.NONE);
        assertThat(applicationService.apply(guest, postId, false).applicationId()).isNotEqualTo(id);
    }

    @Test
    void 확정_시_남은_신청만_마감하고_수락_이력은_보존한다() {
        long accepted = applicationService.apply(guest, postId, false).applicationId();
        recruitmentChatService.open(other, postId);
        long pending = applicationService.apply(other, postId, false).applicationId();
        applicationService.respond(host, accepted, Decision.ACCEPTED);
        assertThat(applicationService.find(other, pending).status()).isEqualTo(Status.PENDING);
        recruitmentService.confirm(host, postId);
        flush();
        assertThat(applicationService.find(guest, accepted).status()).isEqualTo(Status.ACCEPTED);
        assertThat(jdbc.queryForObject("select status from recruitment_application where id = ?", String.class, pending))
                .isEqualTo("CLOSED");
    }

    @Test
    void 기간이_만료되면_상세와_목록에_만료로_표시하고_응답과_철회를_막는다() throws Exception {
        long id = applicationService.apply(guest, postId, false).applicationId();
        jdbc.update("update recruitment set start_date = ?, end_date = ? where id = ?",
                today.minusDays(3), today.minusDays(1), postId);
        flush();
        assertThat(applicationService.find(host, id).status()).isEqualTo(Status.EXPIRED);
        assertThat(applicationService.findMine(guest).getFirst().status()).isEqualTo(Status.EXPIRED);
        mvc.perform(delete(APPLICATION, id).with(as(guest))).andExpect(status().isConflict());
        mvc.perform(patch(APPLICATION, id).with(as(host)).contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"ACCEPTED\"}")).andExpect(status().isConflict());
    }

    @Test
    void 글을_삭제하면_대기_신청을_닫고_조회에서_제외한다() throws Exception {
        long id = applicationService.apply(guest, postId, false).applicationId();
        recruitmentService.delete(host, postId);
        flush();
        assertThat(jdbc.queryForObject("select status from recruitment_application where id = ?", String.class, id))
                .isEqualTo("CLOSED");
        assertThat(applicationService.findMine(guest)).isEmpty();
        mvc.perform(get(APPLICATION, id).with(as(guest))).andExpect(status().isNotFound());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void 마지막_자리에_동시에_수락해도_한_명만_추가된다() throws Exception {
        long otherRoom = recruitmentChatService.open(other, postId).roomId();
        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            long first = applicationService.apply(guest, postId, false).applicationId();
            long second = applicationService.apply(other, postId, false).applicationId();
            CountDownLatch start = new CountDownLatch(1);
            Future<Boolean> one = pool.submit(() -> accept(start, first));
            Future<Boolean> two = pool.submit(() -> accept(start, second));
            start.countDown();
            assertThat(List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(true, false);
            assertThat(applicationService.findReceived(host, postId)).extracting(RecruitmentApplicationResult::status)
                    .containsExactlyInAnyOrder(Status.ACCEPTED, Status.PENDING);
            assertThat(recruitmentService.findMembersForHost(host, postId)).hasSize(1);
        } finally {
            cleanup(otherRoom);
        }
    }

    private void cleanup(long otherRoom) {
        jdbc.update("delete from notification where receiver_id in (?, ?, ?)", host, guest, other);
        jdbc.update("delete from recruitment_application where room_id in (?, ?)", roomId, otherRoom);
        jdbc.update("delete from recruitment_chat where recruitment_id = ?", postId);
        jdbc.update("delete from recruitment_member where recruitment_id = ?", postId);
        jdbc.update("delete from recruitment where id = ?", postId);
        jdbc.update("delete from chat_message where room_id in (?, ?)", roomId, otherRoom);
        jdbc.update("delete from room_member where room_id in (?, ?)", roomId, otherRoom);
        jdbc.update("delete from room where id in (?, ?)", roomId, otherRoom);
        jdbc.update("delete from users where id in (?, ?, ?)", host, guest, other);
    }

    private boolean accept(CountDownLatch start, long id) throws InterruptedException {
        start.await();
        try {
            applicationService.respond(host, id, Decision.ACCEPTED);
            return true;
        } catch (BusinessException exception) {
            assertThat(exception.getErrorCode()).isEqualTo(RecruitmentErrorCode.RECRUITMENT_FULL);
            return false;
        }
    }

    private void assertAlert(long userId, long id, NotificationType type) {
        assertThat(notificationService.findAll(new NotificationListQuery(userId, null, 20, false)))
                .filteredOn(alert -> alert.type() == type && alert.targetType() == NotificationTargetType.RECRUITMENT_APPLICATION
                        && alert.targetId() == id).singleElement()
                .satisfies(alert -> assertThat(alert.context()).isEqualTo("함께 가요"));
    }

    private SaveRecruitmentCommand command(int start, int capacity) {
        long destination = destinationRepository.findActiveByName("제주").getFirst().getId();
        return new SaveRecruitmentCommand(destination, today.plusDays(start), today.plusDays(start + 2),
                capacity, null, null, null, "함께 가요", "제주 여행",
                Map.of("planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4));
    }

    private long user(String nickname) {
        return userRepository.save(User.builder().nickname(nickname).role(Role.USER).build()).getId();
    }

    private void flush() {
        entityManager.flush();
        entityManager.clear();
    }

    private RequestPostProcessor as(long id) {
        var account = new AuthenticatedAccount(id, "user@example.com", "회원", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
