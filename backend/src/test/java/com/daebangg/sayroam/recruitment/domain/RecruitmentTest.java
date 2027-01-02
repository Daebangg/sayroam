package com.daebangg.sayroam.recruitment.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.exception.ErrorCode;
import com.daebangg.sayroam.recruitment.domain.error.RecruitmentErrorCode;
import com.daebangg.sayroam.user.domain.Gender;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecruitmentTest {
    private static final long HOST = 1L;
    private static final long GUEST = 2L;
    private static final long OTHER = 3L;
    private static final LocalDate TODAY = LocalDate.of(2030, 7, 1);
    private static final TravelPeriod PERIOD = new TravelPeriod(TODAY, TODAY.plusDays(2));
    private static final Map<String, Integer> STYLE = Map.of(
            "planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4);

    private final Recruitment recruitment = post().build();

    @Test
    void 생성할_때_정원과_연령_여행기간_본문을_검증한다() {
        fails(CommonErrorCode.INVALID_INPUT, () -> post().capacity(1).build());
        fails(CommonErrorCode.INVALID_INPUT, () -> post().preferredMinAge(30).preferredMaxAge(20).build());
        fails(CommonErrorCode.INVALID_INPUT, () -> post().preferredMaxAge(-1).build());
        fails(CommonErrorCode.INVALID_INPUT, () -> post().title(" ").build());
        fails(CommonErrorCode.INVALID_INPUT, () -> post().description(null).build());
        fails(RecruitmentErrorCode.RECRUITMENT_EXPIRED, () -> post().today(PERIOD.endDate().plusDays(1)).build());
    }

    @Test
    void 여행_스타일은_작성_시점의_네_응답을_복사한다() {
        Map<String, Integer> answers = new HashMap<>(STYLE);
        Recruitment created = post().travelStyle(answers).build();
        answers.put("planning", 6);
        assertThat(created.getTravelStyle()).isEqualTo(STYLE);
        fails(CommonErrorCode.INVALID_INPUT, () -> post().travelStyle(answers).build());
        answers.remove("planning");
        fails(CommonErrorCode.INVALID_INPUT, () -> post().travelStyle(answers).build());
    }

    @Test
    void 방장만_수정하며_여행지나_기간이_바뀌면_대기신청_취소가_필요하다() {
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> update(GUEST, 8, PERIOD, 2));
        assertThat(update(HOST, 7, PERIOD, 3)).isFalse();
        assertThat(recruitment.getTravelStyle()).isEqualTo(STYLE);
        assertThat(update(HOST, 8, PERIOD, 3)).isTrue();
        assertThat(update(HOST, 8, new TravelPeriod(TODAY, TODAY), 3)).isTrue();
    }

    @Test
    void 나이와_성별_조건의_추가_변경_해제만_대기_신청을_취소한다() {
        assertThat(changeRequirements(20, 30, null)).isTrue();
        assertThat(changeRequirements(20, 30, null)).isFalse();
        assertThat(changeRequirements(21, 30, null)).isTrue();
        assertThat(changeRequirements(21, 29, null)).isTrue();
        assertThat(changeRequirements(21, 29, Gender.FEMALE)).isTrue();
        assertThat(changeRequirements(21, 29, Gender.MALE)).isTrue();
        assertThat(changeRequirements(null, null, null)).isTrue();
    }

    private boolean changeRequirements(Integer min, Integer max, Gender gender) {
        return recruitment.update(HOST, 7, PERIOD, 3, min, max, gender, "제주 여행", "같이 가요", null, TODAY);
    }

    @Test
    void 방장도_정원에_포함하고_자리가_생기면_다시_모집한다() {
        assertThat(recruitment.getMemberCount()).isOne();
        fails(CommonErrorCode.ACCESS_DENIED, () -> RecruitmentMember.join(recruitment, OTHER, GUEST, null, TODAY));
        fails(CommonErrorCode.INVALID_INPUT, () -> join(HOST));
        RecruitmentMember member = join(GUEST);
        assertThat(member.getRecruitmentId()).isEqualTo(recruitment.getId());
        assertThat(recruitment.isRecruiting(TODAY)).isFalse();
        fails(RecruitmentErrorCode.RECRUITMENT_FULL, () -> join(OTHER));
        fails(RecruitmentErrorCode.RECRUITMENT_ALREADY_JOINED,
                () -> RecruitmentMember.join(recruitment, HOST, GUEST, member, TODAY));
        assertThat(recruitment.getMemberCount()).isEqualTo(2);

        member.leave(GUEST, TODAY);
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.LEFT);
        assertThat(recruitment.isRecruiting(TODAY)).isTrue();
        fails(CommonErrorCode.ACCESS_DENIED, () -> member.leave(GUEST, TODAY));
        assertThat(recruitment.getMemberCount()).isOne();
        assertThat(RecruitmentMember.join(recruitment, HOST, GUEST, member, TODAY)).isSameAs(member);
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.JOINED);
        assertThat(recruitment.getMemberCount()).isEqualTo(2);
    }

    @Test
    void 다른_모집글이나_회원의_참여_이력을_사용할_수_없다() {
        RecruitmentMember member = join(GUEST);
        member.leave(GUEST, TODAY);
        Recruitment otherPost = post().id(43L).build();

        fails(CommonErrorCode.INVALID_INPUT, () -> RecruitmentMember.join(otherPost, HOST, GUEST, member, TODAY));
        fails(CommonErrorCode.INVALID_INPUT, () -> RecruitmentMember.join(recruitment, HOST, OTHER, member, TODAY));
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.LEFT);
        assertThat(recruitment.getMemberCount()).isOne();
        assertThat(otherPost.getMemberCount()).isOne();
    }

    @Test
    void 정원이_차면_참여_취소_상태를_유지한다() {
        RecruitmentMember member = join(GUEST);
        member.leave(GUEST, TODAY);
        join(OTHER);

        fails(RecruitmentErrorCode.RECRUITMENT_FULL,
                () -> RecruitmentMember.join(recruitment, HOST, GUEST, member, TODAY));
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.LEFT);
        assertThat(recruitment.getMemberCount()).isEqualTo(2);
    }

    @Test
    void 내보내기는_방장만_가능하고_내보낸_멤버는_재참여할_수_없다() {
        RecruitmentMember member = join(GUEST);
        fails(CommonErrorCode.ACCESS_DENIED, () -> member.leave(OTHER, TODAY));
        fails(CommonErrorCode.ACCESS_DENIED, () -> member.remove(OTHER, TODAY));
        member.remove(HOST, TODAY);
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_REMOVED,
                () -> RecruitmentMember.join(recruitment, HOST, GUEST, member, TODAY));
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_NOT_FOUND, () -> member.remove(HOST, TODAY));
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.REMOVED);
        assertThat(recruitment.getMemberCount()).isOne();
    }

    @Test
    void 멤버가_있으면_여행지와_기간을_유지하고_현재_인원_미만으로_줄일_수_없다() {
        join(GUEST);
        fails(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED, () -> update(HOST, 8, PERIOD, 3));
        fails(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED,
                () -> update(HOST, 7, new TravelPeriod(TODAY, TODAY), 3));
        fails(RecruitmentErrorCode.RECRUITMENT_PLAN_LOCKED, () -> recruitment.delete(HOST, TODAY));
        assertThat(recruitment.getDestinationId()).isEqualTo(7);
        assertThat(recruitment.getPeriod()).isEqualTo(PERIOD);
        assertThat(recruitment.getCapacity()).isEqualTo(2);

        update(HOST, 7, PERIOD, 3);
        join(OTHER);
        fails(RecruitmentErrorCode.RECRUITMENT_FULL, () -> update(HOST, 7, PERIOD, 2));
        assertThat(recruitment.getCapacity()).isEqualTo(3);
    }

    @Test
    void 방장_외_한_명부터_확정하고_확정_이후에는_모집_멤버를_변경하지_않는다() {
        fails(RecruitmentErrorCode.RECRUITMENT_MEMBER_REQUIRED, () -> recruitment.confirm(HOST, 9, TODAY));
        update(HOST, 7, PERIOD, 4);
        RecruitmentMember member = join(GUEST);
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> recruitment.confirm(GUEST, 9, TODAY));
        recruitment.confirm(HOST, 9, TODAY);
        fails(RecruitmentErrorCode.RECRUITMENT_CONFIRMED, () -> recruitment.confirm(HOST, 10, TODAY));
        fails(RecruitmentErrorCode.RECRUITMENT_CONFIRMED, () -> member.leave(GUEST, TODAY));
        fails(RecruitmentErrorCode.RECRUITMENT_CONFIRMED, () -> member.remove(HOST, TODAY));
        fails(RecruitmentErrorCode.RECRUITMENT_CONFIRMED, () -> join(OTHER));
        assertThat(member.getStatus()).isEqualTo(RecruitmentMember.Status.JOINED);
        assertThat(recruitment.getTripId()).isEqualTo(9L);
        assertThat(recruitment.isRecruiting(TODAY)).isFalse();
        assertThat(recruitment.isExpired(PERIOD.endDate().plusDays(1))).isFalse();
    }

    @Test
    void 미확정_모집은_종료일_다음날부터_만료된다() {
        LocalDate tomorrow = PERIOD.endDate().plusDays(1);
        assertThat(recruitment.isRecruiting(PERIOD.endDate())).isTrue();
        assertThat(recruitment.isExpired(tomorrow)).isTrue();
        fails(RecruitmentErrorCode.RECRUITMENT_EXPIRED,
                () -> RecruitmentMember.join(recruitment, HOST, GUEST, null, tomorrow));
        assertThat(recruitment.getMemberCount()).isOne();
    }

    @Test
    void 방장이_삭제한_모집은_더_이상_변경할_수_없다() {
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> recruitment.delete(OTHER, TODAY));
        recruitment.delete(HOST, TODAY);
        assertThat(recruitment.isDeleted()).isTrue();
        assertThat(recruitment.isRecruiting(TODAY)).isFalse();
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> join(GUEST));
        fails(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND, () -> update(HOST, 7, PERIOD, 3));
    }

    private Recruitment.RecruitmentBuilder post() {
        return Recruitment.builder().id(42L).hostId(HOST).destinationId(7).period(PERIOD).capacity(2)
                .title("제주 여행").description("같이 가요").travelStyle(STYLE).today(TODAY);
    }

    private RecruitmentMember join(long memberUserId) {
        return RecruitmentMember.join(recruitment, HOST, memberUserId, null, TODAY);
    }

    private boolean update(long userId, long destinationId, TravelPeriod period, int capacity) {
        return recruitment.update(userId, destinationId, period, capacity, null, null, null,
                "제주 여행", "같이 가요", null, TODAY);
    }

    private void fails(ErrorCode expected, ThrowableAssert.ThrowingCallable action) {
        assertThatThrownBy(action).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(expected));
    }
}
