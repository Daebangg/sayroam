package com.daebangg.sayroam.recruitment.infrastructure;

import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentSummaryResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentRepository;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Gender;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class RecruitmentRepositoryTest extends DatabaseIntegrationTest {
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));
    private static final LocalDate START = TODAY.plusDays(10);
    private static final LocalDate END = START.plusDays(2);
    private static final FindRecruitmentsQuery ALL = new FindRecruitmentsQuery(null, null, null, null, 0, 20);
    private static final Map<String, Integer> STYLE = Map.of(
            "planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4);

    @Autowired
    RecruitmentService service;
    @Autowired
    RecruitmentRepository recruitmentRepository;
    @Autowired
    RecruitmentQueryRepository recruitmentQueryRepository;
    @Autowired
    UserJpaRepository userRepository;
    @Autowired
    DestinationJpaRepository destinationRepository;
    @Autowired
    RoomService roomService;
    @Autowired
    EntityManager entityManager;
    @Autowired
    JdbcTemplate jdbc;

    private long host;
    private long guest;
    private long other;
    private long destination;

    @BeforeEach
    void setUp() {
        host = user("방장", Gender.MALE, 31);
        guest = user("동행", Gender.FEMALE, 25);
        other = user("다른 회원", Gender.MALE, 25);
        destination = destinationRepository.findActiveByName("제주").getFirst().getId();
    }

    @Test
    void 저장된_스타일과_여행기간을_복원하고_수정_잠금과_삭제를_적용한다() {
        profile(host);
        long id = create(host, "제주", null);
        jdbc.update("delete from user_travel_style where user_id = ?", host);
        reload();
        Recruitment locked = recruitmentRepository.findByIdForUpdate(id).orElseThrow();
        assertThat(entityManager.getLockMode(locked)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
        assertThat(locked.getTravelStyle()).isEqualTo(STYLE);
        assertThat(locked.getPeriod().startDate()).isEqualTo(START);
        assertThat(service.update(host, id, command("변경", null)).recruitment().title()).isEqualTo("변경");
        reload();
        assertThat(service.find(null, id).recruitment().travelStyle()).isEqualTo(STYLE);
        service.delete(host, id);
        reload();
        assertThat(recruitmentRepository.findById(id).orElseThrow().isDeleted()).isTrue();
        assertThat(recruitmentQueryRepository.findDetail(host, id, TODAY)).isEmpty();
        assertThat(service.findMine(host, ALL).recruitments()).isEmpty();
        assertThat(service.findAll(ALL).recruitments()).isEmpty();
    }

    @Test
    void 기간_겹침과_검색어를_적용한_뒤_최신순으로_페이지를_나눈다() {
        long first = create(host, "제주 100%", STYLE);
        long second = create(other, "제주 100% 여행", STYLE);
        create(host, "제주 100명", STYLE);
        reload();
        FindRecruitmentsQuery filter = new FindRecruitmentsQuery(destination, END, null, " 100% ", 0, 1);
        RecruitmentPageResult page = service.findAll(filter);
        assertThat(page.hasNext()).isTrue();
        assertThat(page.recruitments()).extracting(RecruitmentSummaryResult::recruitmentId).containsExactly(second);
        RecruitmentPageResult next = service.findAll(new FindRecruitmentsQuery(destination, END, null, "100%", 1, 1));
        assertThat(next.hasNext()).isFalse();
        assertThat(next.recruitments()).extracting(RecruitmentSummaryResult::recruitmentId).containsExactly(first);
        assertThat(service.findMine(host, filter).recruitments()).singleElement().satisfies(row -> {
            assertThat(row.host().nickname()).isEqualTo("방장");
            assertThat(row.destinationName()).isEqualTo("제주");
        });
        assertThat(service.findAll(new FindRecruitmentsQuery(null, null, START.minusDays(1), null, 0, 5))
                .recruitments()).isEmpty();
        assertThat(recruitmentQueryRepository.findDetail(null, first, END.plusDays(1)).orElseThrow()
                .recruitment().status()).isEqualTo(RecruitmentSummaryResult.Status.EXPIRED);
    }

    @Test
    void 목록은_이모지를_자르지_않고_본문을_미리보기로_줄이고_상세는_원문을_유지한다() {
        String prefix = "가".repeat(119) + "🛫";
        String description = prefix + " 다음 일정";
        var detail = service.create(host, new SaveRecruitmentCommand(destination, START, END, 2,
                null, null, null, "제주 여행", description, STYLE));

        assertThat(detail.description()).isEqualTo(description);
        assertThat(service.findAll(ALL).recruitments()).singleElement()
                .extracting(RecruitmentSummaryResult::descriptionPreview).isEqualTo(prefix + "…");
    }

    @Test
    void 프로필_점수_차이로_추천하고_내_글과_참여한_글은_제외한다() {
        long matching = create(host, "같은 스타일", STYLE);
        long different = create(other, "다른 스타일", Map.of(
                "planning", 5, "daily-pace", 4, "time-together", 2, "spending", 1));
        create(guest, "내 글", STYLE);
        assertThat(service.findRecommended(guest, ALL).recruitments()).isEmpty();
        profile(guest);
        assertThat(service.findRecommended(guest, ALL).recruitments())
                .extracting(RecruitmentSummaryResult::recruitmentId).containsExactly(matching, different);
        service.addMember(host, matching, guest);
        reload();
        assertThat(service.findRecommended(guest, ALL).recruitments())
                .extracting(RecruitmentSummaryResult::recruitmentId).containsExactly(different);
        assertThat(service.findJoined(guest, ALL).recruitments())
                .extracting(RecruitmentSummaryResult::recruitmentId).containsExactly(matching);
    }

    @Test
    void 상세는_연령과_성별을_판단하고_문의자의_방과_신청만_공개한다() {
        long id = create(host, "동행", STYLE);
        assertThat(service.find(null, id).chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.LOGIN_REQUIRED);
        assertThat(service.find(host, id).chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.OWN_POST);
        assertThat(service.find(other, id).chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.GENDER_MISMATCH);
        long young = user("어린 회원", Gender.FEMALE, 19);
        assertThat(service.find(young, id).chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.AGE_MISMATCH);
        assertThat(service.find(guest, id).chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.CAN_OPEN);
        long roomId = chat(id);
        jdbc.update("insert into recruitment_application (room_id, status) values (?, 'PENDING')", roomId);
        RecruitmentDetailResult detail = service.find(guest, id);
        assertThat(detail.roomId()).isEqualTo(roomId);
        assertThat(detail.chatAccess()).isEqualTo(RecruitmentDetailResult.ChatAccess.EXISTING_ROOM);
        assertThat(detail.participation()).isEqualTo(RecruitmentDetailResult.Participation.PENDING);
        assertThat(service.find(other, id).roomId()).isNull();
        assertThat(service.find(host, id).roomId()).isNull();
        assertThat(service.find(guest, create(host, "두 번째", STYLE)).roomId()).isNull();
        roomService.leave(roomId, guest);
        reload();
        assertThat(service.find(guest, id).roomId()).isNull();
    }

    @Test
    void 한_대화방에서_새로_신청할_수_있지만_두_신청을_동시에_대기시킬_수_없다() {
        long id = create(host, "동행", STYLE);
        long roomId = chat(id);
        String apply = "insert into recruitment_application (room_id, status) values (?, 'PENDING')";
        jdbc.update(apply, roomId);
        jdbc.update("update recruitment_application set status = 'WITHDRAWN' where room_id = ?", roomId);
        assertThat(service.find(guest, id).participation()).isEqualTo(RecruitmentDetailResult.Participation.NONE);

        jdbc.update(apply, roomId);
        assertThat(service.find(guest, id).participation()).isEqualTo(RecruitmentDetailResult.Participation.PENDING);
        assertThatThrownBy(() -> jdbc.update(apply, roomId)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void 모집글과_신청과_채팅과_명단에_성별과_연령대를_표시한다() {
        long id = create(host, "동행", STYLE);
        long roomId = chat(id);
        jdbc.update("insert into recruitment_application (room_id, status) values (?, 'PENDING')", roomId);
        reload();
        var owner = service.find(null, id).recruitment().host();
        assertThat(owner.ageDecade()).isEqualTo(30);
        assertThat(owner.gender()).isEqualTo(Gender.MALE);
        var applicant = recruitmentQueryRepository.findReceivedApplications(host, id, TODAY).getFirst().applicant();
        assertThat(applicant.ageDecade()).isEqualTo(20);
        assertThat(applicant.gender()).isEqualTo(Gender.FEMALE);
        var chat = recruitmentQueryRepository.findChat(host, roomId, TODAY).orElseThrow();
        assertThat(chat.guest()).isEqualTo(applicant);
        assertThat(chat.application().applicant()).isEqualTo(applicant);
        service.addMember(host, id, guest);
        reload();
        var member = service.findMembersForHost(host, id).getFirst().member();
        assertThat(member).isEqualTo(applicant);
        assertThat(service.findMemberProfiles(guest, id)).containsExactly(owner, member);
        assertThat(recruitmentQueryRepository.findMemberProfiles(other, id)).isEmpty();
    }

    @Test
    void 방장이_채팅을_나가도_모집_명단에는_멤버가_남는다() {
        long id = create(host, "동행", STYLE);
        long roomId = chat(id);
        service.addMember(host, id, guest);
        roomService.leave(roomId, host);
        reload();
        assertThat(service.findMembersForHost(host, id)).singleElement().satisfies(row -> {
            assertThat(row.member().userId()).isEqualTo(guest);
            assertThat(row.roomId()).isNull();
        });
    }

    @Test
    void 멤버_이력과_명단을_분리하고_퇴출된_멤버는_다시_참여할_수_없다() {
        long id = create(host, "동행", STYLE);
        long roomId = chat(id);
        service.addMember(host, id, guest);
        reload();
        assertThat(service.findMembersForHost(host, id)).extracting(RecruitmentMemberResult::roomId)
                .containsExactly(roomId);
        assertThat(recruitmentQueryRepository.findMembersForHost(other, id)).isEmpty();
        assertThat(service.findMemberProfiles(guest, id)).extracting(RecruitmentProfileResult::userId)
                .containsExactly(host, guest);
        assertThat(recruitmentQueryRepository.findMemberProfiles(other, id)).isEmpty();
        assertThat(service.find(guest, id).recruitment().status()).isEqualTo(RecruitmentSummaryResult.Status.CLOSED);
        service.leave(guest, id);
        reload();
        assertThat(service.findJoined(guest, ALL).recruitments()).isEmpty();
        assertThat(recruitmentQueryRepository.findMemberProfiles(guest, id)).isEmpty();
        service.addMember(host, id, guest);
        reload();
        service.removeMember(host, id, guest);
        reload();
        assertThat(service.find(guest, id).participation()).isEqualTo(RecruitmentDetailResult.Participation.REMOVED);
        assertThat(service.findMembersForHost(host, id)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from recruitment_member where recruitment_id = ?",
                Long.class, id)).isOne();
        assertThatThrownBy(() -> service.addMember(host, id, guest)).isInstanceOfSatisfying(BusinessException.class,
                failure -> assertThat(failure.getErrorCode()).isEqualTo(RecruitmentErrorCode.RECRUITMENT_MEMBER_REMOVED));
    }

    private long user(String nickname, Gender gender, int age) {
        User user = User.builder().nickname(nickname).role(Role.USER).gender(gender).build();
        user.changeBirthDate(TODAY.minusYears(age), TODAY);
        return userRepository.save(user).getId();
    }

    private void profile(long userId) {
        STYLE.forEach((code, score) -> jdbc.update("""
                insert into user_travel_style (user_id, item_id, score, created_at, updated_at)
                select ?, id, ?, now(), now() from travel_style_item where code = ?
                """, userId, score, code));
    }

    private long create(long hostId, String title, Map<String, Integer> style) {
        return service.create(hostId, command(title, style)).recruitment().recruitmentId();
    }

    private SaveRecruitmentCommand command(String title, Map<String, Integer> style) {
        return new SaveRecruitmentCommand(destination, START, END, 2, 20, 30, Gender.FEMALE, title, "함께 가요", style);
    }

    private long chat(long id) {
        long roomId = roomService.createForRecruitment(host, guest);
        jdbc.update("insert into recruitment_chat (room_id, recruitment_id, guest_id) values (?, ?, ?)",
                roomId, id, guest);
        return roomId;
    }

    private void reload() {
        entityManager.flush();
        entityManager.clear();
    }
}
