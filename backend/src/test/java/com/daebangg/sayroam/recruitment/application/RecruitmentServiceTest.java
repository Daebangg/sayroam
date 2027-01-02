package com.daebangg.sayroam.recruitment.application;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.destination.application.service.DestinationService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.exception.ErrorCode;
import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.dto.TravelStyleAnswerResult;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMemberRepository;
import com.daebangg.sayroam.recruitment.domain.RecruitmentRepository;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentConfirmed;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentDeleted;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentMemberChanged;
import com.daebangg.sayroam.recruitment.domain.event.RecruitmentPlanChanged;
import com.daebangg.sayroam.trip.application.dto.CreateTripCommand;
import com.daebangg.sayroam.trip.application.service.TripService;
import com.daebangg.sayroam.user.application.service.UserService;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class RecruitmentServiceTest {
    private static final long HOST = 1L;
    private static final long GUEST = 2L;
    private static final long POST = 42L;
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Asia/Seoul"));
    private static final LocalDate START = TODAY.plusDays(10);
    private static final LocalDate END = START.plusDays(2);
    private static final Map<String, Integer> STYLE = Map.of(
            "planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4);

    private final RecruitmentRepository recruitmentRepository = mock();
    private final RecruitmentMemberRepository recruitmentMemberRepository = mock();
    private final RecruitmentQueryRepository recruitmentQueryRepository = mock();
    private final DestinationService destinationService = mock();
    private final UserService userService = mock();
    private final TripService tripService = mock();
    private final ApplicationEventPublisher eventPublisher = mock();
    private final RecruitmentService service = new RecruitmentService(recruitmentRepository,
            recruitmentMemberRepository, recruitmentQueryRepository, destinationService, userService,
            tripService, eventPublisher);
    private final Recruitment post = Recruitment.builder().id(POST).hostId(HOST).destinationId(7)
            .period(new TravelPeriod(START, END)).capacity(3).title("제주").description("같이 가요")
            .travelStyle(STYLE).today(TODAY).build();

    @Test
    void 스타일을_생략하면_프로필을_복사하고_저장된_ID로_상세를_조회한다() {
        given(userService.lockActiveUsers(List.of(HOST))).willReturn(Set.of(HOST));
        given(destinationService.isAvailable(7L)).willReturn(true);
        given(recruitmentQueryRepository.findTravelStyleAnswers(HOST)).willReturn(STYLE.entrySet().stream()
                .map(entry -> new TravelStyleAnswerResult(entry.getKey(), entry.getValue())).toList());
        given(recruitmentRepository.save(any(Recruitment.class))).willReturn(post);
        RecruitmentDetailResult detail = stubDetail();

        assertThat(service.create(HOST, command(7, null))).isSameAs(detail);

        ArgumentCaptor<Recruitment> captor = ArgumentCaptor.forClass(Recruitment.class);
        verify(recruitmentRepository).save(captor.capture());
        Recruitment created = captor.getValue();
        assertThat(created.getId()).isNull();
        assertThat(created.getHostId()).isEqualTo(HOST);
        assertThat(created.getTravelStyle()).isEqualTo(STYLE);
        assertThat(created.getPeriod()).isEqualTo(new TravelPeriod(START, END));
    }

    @Test
    void 직접_입력한_스타일이_있으면_프로필을_조회하지_않는다() {
        given(userService.lockActiveUsers(List.of(HOST))).willReturn(Set.of(HOST));
        given(destinationService.isAvailable(7L)).willReturn(true);
        given(recruitmentRepository.save(any(Recruitment.class))).willReturn(post);
        stubDetail();

        service.create(HOST, command(7, STYLE));

        verify(recruitmentQueryRepository, never()).findTravelStyleAnswers(anyLong());
    }

    @Test
    void 비활성_여행지에는_모집글을_저장하지_않는다() {
        given(userService.lockActiveUsers(List.of(HOST))).willReturn(Set.of(HOST));
        fails(RecruitmentErrorCode.RECRUITMENT_DESTINATION_UNAVAILABLE, () -> service.create(HOST, command(7, STYLE)));
        verifyNoInteractions(recruitmentRepository, recruitmentQueryRepository);
    }

    @Test
    void 여행지나_기간이_바뀐_경우에만_일정_변경을_알린다() {
        lockPost();
        given(destinationService.isAvailable(7L)).willReturn(true);
        given(destinationService.isAvailable(8L)).willReturn(true);
        RecruitmentDetailResult detail = stubDetail();

        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> service.update(GUEST, POST, command(7, null)));
        assertThat(service.update(HOST, POST, command(7, null))).isSameAs(detail);
        verifyNoInteractions(eventPublisher);
        service.update(HOST, POST, command(8, null));

        assertThat(post.getDestinationId()).isEqualTo(8);
        assertThat(post.getTravelStyle()).isEqualTo(STYLE);
        verify(eventPublisher).publishEvent(new RecruitmentPlanChanged(POST, post.getTitle()));
    }

    @Test
    void 삭제한_글은_다시_수정할_수_없다() {
        lockPost();
        service.delete(HOST, POST);
        assertThat(post.isDeleted()).isTrue();
        verify(recruitmentRepository).save(post);
        verify(eventPublisher).publishEvent(new RecruitmentDeleted(POST));
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> service.update(HOST, POST, command(7, STYLE)));
    }

    @Test
    void 모집글을_잠근_후_이력을_조회하고_신규_참여와_재참여를_처리한다() {
        lockPost();
        given(userService.lockActiveUsers(List.of(GUEST, HOST))).willReturn(Set.of(HOST, GUEST));
        service.addMember(HOST, POST, GUEST);

        ArgumentCaptor<RecruitmentMember> captor = ArgumentCaptor.forClass(RecruitmentMember.class);
        InOrder order = inOrder(recruitmentRepository, recruitmentMemberRepository);
        order.verify(recruitmentRepository).findByIdForUpdate(POST);
        order.verify(recruitmentMemberRepository).findByUserIdAndRecruitmentId(GUEST, POST);
        order.verify(recruitmentMemberRepository).save(captor.capture());
        order.verify(recruitmentRepository).save(post);
        RecruitmentMember member = captor.getValue();
        given(recruitmentMemberRepository.findByUserIdAndRecruitmentId(GUEST, POST)).willReturn(Optional.of(member));
        fails(RecruitmentErrorCode.RECRUITMENT_ALREADY_JOINED, () -> service.addMember(HOST, POST, GUEST));
        service.leave(GUEST, POST);
        assertThat(post.getMemberCount()).isOne();
        service.addMember(HOST, POST, GUEST);
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.JOINED);
        assertThat(post.getMemberCount()).isEqualTo(2);

        service.removeMember(HOST, POST, GUEST);
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_REMOVED, () -> service.addMember(HOST, POST, GUEST));
        assertThat(post.getMemberCount()).isOne();

        ArgumentCaptor<RecruitmentMemberChanged> changes = ArgumentCaptor.forClass(RecruitmentMemberChanged.class);
        verify(eventPublisher, times(4)).publishEvent(changes.capture());
        assertThat(changes.getAllValues()).allSatisfy(change -> {
            assertThat(change.recruitmentId()).isEqualTo(POST);
            assertThat(change.hostId()).isEqualTo(HOST);
            assertThat(change.userId()).isEqualTo(GUEST);
        }).extracting(RecruitmentMemberChanged::status).containsExactly(
                RecruitmentMember.Status.JOINED, RecruitmentMember.Status.LEFT,
                RecruitmentMember.Status.JOINED, RecruitmentMember.Status.REMOVED);
        assertThat(changes.getAllValues()).extracting(RecruitmentMemberChanged::eventId)
                .doesNotContainNull().doesNotHaveDuplicates();
    }

    @Test
    void 방장이_아니면_다른_회원의_이력을_조회하지_않는다() {
        lockPost();
        fails(CommonErrorCode.ACCESS_DENIED, () -> service.addMember(GUEST, POST, 3L));
        fails(CommonErrorCode.ACCESS_DENIED, () -> service.removeMember(GUEST, POST, 3L));
        verifyNoInteractions(recruitmentMemberRepository, eventPublisher);
    }

    @Test
    void 확정하면_현재_멤버와_목적지_기간을_여행에_전달하고_두_번_생성하지_않는다() {
        lockPost();
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_REQUIRED, () -> service.confirm(HOST, POST));
        joinGuest();
        CreateTripCommand command = new CreateTripCommand(7L, START, END, null);
        given(tripService.create(HOST, command, List.of(GUEST))).willReturn(99L);

        assertThat(service.confirm(HOST, POST)).isEqualTo(99L);
        assertThat(post.getTripId()).isEqualTo(99L);
        fails(RecruitmentErrorCode.RECRUITMENT_CONFIRMED, () -> service.confirm(HOST, POST));
        verify(tripService).create(HOST, command, List.of(GUEST));
        verify(eventPublisher).publishEvent(new RecruitmentConfirmed(POST, 99L, List.of(GUEST), post.getTitle()));
    }

    @Test
    void 회원이_탈퇴했거나_명단과_인원이_다르면_여행을_생성하지_않는다() {
        lockPost();
        joinGuest();
        given(userService.lockActiveUsers(List.of(GUEST, HOST))).willReturn(Set.of(HOST));
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE, () -> service.confirm(HOST, POST));
        given(recruitmentMemberRepository.findAllByRecruitmentIdAndStatus(POST, RecruitmentMember.Status.JOINED))
                .willReturn(List.of());
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE, () -> service.confirm(HOST, POST));
        assertThat(post.getTripId()).isNull();
        verifyNoInteractions(tripService, eventPublisher);
    }

    @Test
    void 여행_생성_실패시_모집글을_확정하지_않는다() {
        lockPost();
        joinGuest();
        given(tripService.create(eq(HOST), any(CreateTripCommand.class), eq(List.of(GUEST))))
                .willThrow(new BusinessException(CommonErrorCode.INVALID_INPUT));
        fails(CommonErrorCode.INVALID_INPUT, () -> service.confirm(HOST, POST));
        assertThat(post.getTripId()).isNull();
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 방장과_참여자의_명단을_분리하고_탈퇴자에게는_프로필을_공개하지_않는다() {
        given(recruitmentRepository.findById(POST)).willReturn(Optional.of(post));
        RecruitmentMember member = joinGuest();
        RecruitmentProfileResult guest = new RecruitmentProfileResult(GUEST, "동행", null);
        RecruitmentMemberResult row = new RecruitmentMemberResult(guest, 123L);
        given(recruitmentQueryRepository.findMembersForHost(HOST, POST)).willReturn(List.of(row));
        given(recruitmentQueryRepository.findMemberProfiles(GUEST, POST)).willReturn(List.of(guest));

        fails(CommonErrorCode.ACCESS_DENIED, () -> service.findMembersForHost(GUEST, POST));
        assertThat(service.findMembersForHost(HOST, POST)).containsExactly(row);
        assertThat(service.findMemberProfiles(GUEST, POST)).containsExactly(guest);
        member.leave(GUEST, TODAY);
        fails(CommonErrorCode.ACCESS_DENIED, () -> service.findMemberProfiles(GUEST, POST));
        verify(recruitmentQueryRepository).findMemberProfiles(GUEST, POST);
        verify(recruitmentQueryRepository, never()).findMembersForHost(GUEST, POST);
    }

    @Test
    void 상세는_비회원도_조회하고_없는_글은_예외를_반환한다() {
        RecruitmentDetailResult detail = mock();
        given(recruitmentQueryRepository.findDetail(eq(null), eq(POST), any(LocalDate.class)))
                .willReturn(Optional.of(detail));
        assertThat(service.find(null, POST)).isSameAs(detail);
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> service.find(null, 999L));
    }

    @Test
    void 목록별로_동일한_필터와_요청자의_ID를_전달한다() {
        FindRecruitmentsQuery query = new FindRecruitmentsQuery(7L, START, END, "제주", 1, 20);
        RecruitmentPageResult result = new RecruitmentPageResult(List.of(), true);
        given(recruitmentQueryRepository.findAll(eq(query), any(LocalDate.class))).willReturn(result);
        given(recruitmentQueryRepository.findByHostId(eq(HOST), eq(query), any(LocalDate.class))).willReturn(result);
        given(recruitmentQueryRepository.findJoined(eq(GUEST), eq(query), any(LocalDate.class))).willReturn(result);
        given(recruitmentQueryRepository.findRecommended(eq(GUEST), eq(query), any(LocalDate.class))).willReturn(result);

        assertThat(service.findAll(query)).isSameAs(result);
        assertThat(service.findMine(HOST, query)).isSameAs(result);
        assertThat(service.findJoined(GUEST, query)).isSameAs(result);
        assertThat(service.findRecommended(GUEST, query)).isSameAs(result);
        fails(CommonErrorCode.INVALID_INPUT, () -> new FindRecruitmentsQuery(null, END, START, null, 0, 20));
    }

    private void lockPost() {
        given(recruitmentRepository.findByIdForUpdate(POST)).willReturn(Optional.of(post));
    }

    private RecruitmentMember joinGuest() {
        RecruitmentMember member = RecruitmentMember.join(post, HOST, GUEST, null, TODAY);
        given(recruitmentMemberRepository.findByUserIdAndRecruitmentId(GUEST, POST)).willReturn(Optional.of(member));
        given(recruitmentMemberRepository.findAllByRecruitmentIdAndStatus(POST, RecruitmentMember.Status.JOINED))
                .willReturn(List.of(member));
        given(userService.lockActiveUsers(List.of(GUEST, HOST))).willReturn(Set.of(GUEST, HOST));
        return member;
    }

    private RecruitmentDetailResult stubDetail() {
        RecruitmentDetailResult detail = mock();
        given(recruitmentQueryRepository.findDetail(eq(HOST), eq(POST), any(LocalDate.class)))
                .willReturn(Optional.of(detail));
        return detail;
    }

    private SaveRecruitmentCommand command(long destinationId, Map<String, Integer> style) {
        return new SaveRecruitmentCommand(destinationId, START, END, 3, null, null, null, "제주", "같이 가요", style);
    }

    private void fails(ErrorCode expected, ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
