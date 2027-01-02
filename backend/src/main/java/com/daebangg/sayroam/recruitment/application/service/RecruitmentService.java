package com.daebangg.sayroam.recruitment.application.service;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.destination.application.service.DestinationService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.dto.TravelStyleAnswerResult;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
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
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@ConditionalOnProperty(name = "app.recruitment.enabled", havingValue = "true")
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class RecruitmentService {
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final RecruitmentRepository recruitmentRepository;
    private final RecruitmentMemberRepository recruitmentMemberRepository;
    private final RecruitmentQueryRepository recruitmentQueryRepository;
    private final DestinationService destinationService;
    private final UserService userService;
    private final TripService tripService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public RecruitmentDetailResult create(long userId, SaveRecruitmentCommand command) {
        requireActiveUsers(userId, List.of());
        requireActiveDestination(command.destinationId());
        LocalDate today = LocalDate.now(KOREA_ZONE);
        Recruitment recruitment = Recruitment.builder()
                .hostId(userId)
                .destinationId(command.destinationId())
                .period(new TravelPeriod(command.startDate(), command.endDate()))
                .capacity(command.capacity())
                .preferredMinAge(command.preferredMinAge())
                .preferredMaxAge(command.preferredMaxAge())
                .preferredGender(command.preferredGender())
                .title(command.title())
                .description(command.description())
                .travelStyle(command.travelStyle() == null ? profileStyle(userId) : command.travelStyle())
                .today(today)
                .build();
        Recruitment saved = recruitmentRepository.save(recruitment);
        return findDetail(userId, saved.getId(), today);
    }

    private Map<String, Integer> profileStyle(long userId) {
        return recruitmentQueryRepository.findTravelStyleAnswers(userId).stream()
                .collect(Collectors.toMap(TravelStyleAnswerResult::code, TravelStyleAnswerResult::score));
    }

    @Transactional
    public RecruitmentDetailResult update(long userId, long recruitmentId, SaveRecruitmentCommand command) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        recruitment.requireOwner(userId);
        requireActiveDestination(command.destinationId());
        LocalDate today = LocalDate.now(KOREA_ZONE);
        boolean conditionsChanged = recruitment.update(userId, command.destinationId(),
                new TravelPeriod(command.startDate(), command.endDate()), command.capacity(),
                command.preferredMinAge(), command.preferredMaxAge(), command.preferredGender(),
                command.title(), command.description(), command.travelStyle(), today);
        recruitmentRepository.save(recruitment);
        if (conditionsChanged) {
            eventPublisher.publishEvent(new RecruitmentPlanChanged(recruitmentId, recruitment.getTitle()));
        }
        return findDetail(userId, recruitmentId, today);
    }

    @Transactional
    public void delete(long userId, long recruitmentId) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        recruitment.delete(userId, LocalDate.now(KOREA_ZONE));
        recruitmentRepository.save(recruitment);
        eventPublisher.publishEvent(new RecruitmentDeleted(recruitmentId));
    }

    @Transactional
    public long confirm(long userId, long recruitmentId) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        recruitment.ensureConfirmable(userId, today);
        List<Long> memberIds = recruitmentMemberRepository
                .findAllByRecruitmentIdAndStatus(recruitmentId, RecruitmentMember.Status.JOINED)
                .stream().map(RecruitmentMember::getUserId).toList();
        recruitment.requireCurrentMembers(memberIds);
        requireActiveUsers(userId, memberIds);
        TravelPeriod period = recruitment.getPeriod();
        CreateTripCommand command = new CreateTripCommand(recruitment.getDestinationId(),
                period.startDate(), period.endDate(), null);
        long tripId = tripService.create(userId, command, memberIds);
        recruitment.confirm(userId, tripId, today);
        recruitmentRepository.save(recruitment);
        eventPublisher.publishEvent(new RecruitmentConfirmed(recruitmentId, tripId, memberIds, recruitment.getTitle()));
        return tripId;
    }

    /** 참여 신청을 수락하는 트랜잭션에서 호출한다. */
    @Transactional
    public void addMember(long userId, long recruitmentId, long memberUserId) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        recruitment.requireHost(userId);
        requireActiveUsers(userId, List.of(memberUserId));
        LocalDate today = LocalDate.now(KOREA_ZONE);
        if (recruitment.hasParticipationConditions()) {
            RecruitmentDetailResult.Viewer applicant = recruitmentQueryRepository.findViewer(memberUserId, recruitmentId);
            if (applicant == null) {
                throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE);
            }
            recruitment.requireParticipationConditions(applicant.birthDate(), applicant.gender(), today);
        }
        RecruitmentMember existing = recruitmentMemberRepository
                .findByUserIdAndRecruitmentId(memberUserId, recruitmentId).orElse(null);
        RecruitmentMember member = RecruitmentMember.join(recruitment, userId, memberUserId, existing, today);
        saveMember(recruitment, member);
    }

    @Transactional
    public void removeMember(long userId, long recruitmentId, long memberUserId) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        recruitment.requireHost(userId);
        RecruitmentMember member = recruitmentMemberRepository.findByUserIdAndRecruitmentId(memberUserId, recruitmentId)
                .orElseThrow(() -> new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_NOT_FOUND));
        member.remove(userId, LocalDate.now(KOREA_ZONE));
        saveMember(recruitment, member);
    }

    @Transactional
    public void leave(long userId, long recruitmentId) {
        Recruitment recruitment = lockRecruitment(recruitmentId);
        RecruitmentMember member = findParticipant(userId, recruitmentId);
        member.leave(userId, LocalDate.now(KOREA_ZONE));
        saveMember(recruitment, member);
    }

    private void saveMember(Recruitment recruitment, RecruitmentMember member) {
        recruitmentMemberRepository.save(member);
        recruitmentRepository.save(recruitment);
        eventPublisher.publishEvent(new RecruitmentMemberChanged(recruitment.getId(), recruitment.getHostId(),
                member.getUserId(), member.getStatus(), recruitment.getTitle()));
    }

    public List<RecruitmentMemberResult> findMembersForHost(long userId, long recruitmentId) {
        getRecruitment(recruitmentId).requireHost(userId);
        return recruitmentQueryRepository.findMembersForHost(userId, recruitmentId);
    }

    public List<RecruitmentProfileResult> findMemberProfiles(long userId, long recruitmentId) {
        getRecruitment(recruitmentId).ensureVisible();
        findParticipant(userId, recruitmentId).requireJoined(userId);
        return recruitmentQueryRepository.findMemberProfiles(userId, recruitmentId);
    }

    public RecruitmentDetailResult find(@Nullable Long userId, long recruitmentId) {
        return findDetail(userId, recruitmentId, LocalDate.now(KOREA_ZONE));
    }

    public RecruitmentPageResult findAll(FindRecruitmentsQuery query) {
        return recruitmentQueryRepository.findAll(query, LocalDate.now(KOREA_ZONE));
    }

    public RecruitmentPageResult findMine(long userId, FindRecruitmentsQuery query) {
        return recruitmentQueryRepository.findByHostId(userId, query, LocalDate.now(KOREA_ZONE));
    }

    public RecruitmentPageResult findJoined(long userId, FindRecruitmentsQuery query) {
        return recruitmentQueryRepository.findJoined(userId, query, LocalDate.now(KOREA_ZONE));
    }

    public RecruitmentPageResult findRecommended(long userId, FindRecruitmentsQuery query) {
        return recruitmentQueryRepository.findRecommended(userId, query, LocalDate.now(KOREA_ZONE));
    }

    private RecruitmentDetailResult findDetail(@Nullable Long userId, long recruitmentId, LocalDate today) {
        return recruitmentQueryRepository.findDetail(userId, recruitmentId, today)
                .orElseThrow(this::notFound);
    }

    private Recruitment getRecruitment(long recruitmentId) {
        return recruitmentRepository.findById(recruitmentId).orElseThrow(this::notFound);
    }

    private Recruitment lockRecruitment(long recruitmentId) {
        Recruitment recruitment = recruitmentRepository.findByIdForUpdate(recruitmentId).orElseThrow(this::notFound);
        recruitment.ensureVisible();
        return recruitment;
    }

    private BusinessException notFound() {
        return new BusinessException(RecruitmentErrorCode.RECRUITMENT_NOT_FOUND);
    }

    private RecruitmentMember findParticipant(long userId, long recruitmentId) {
        return recruitmentMemberRepository.findByUserIdAndRecruitmentId(userId, recruitmentId)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.ACCESS_DENIED));
    }

    private void requireActiveDestination(long destinationId) {
        if (!destinationService.isAvailable(destinationId)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_DESTINATION_UNAVAILABLE);
        }
    }

    private void requireActiveUsers(long hostId, List<Long> memberIds) {
        List<Long> userIds = new ArrayList<>(memberIds);
        userIds.add(hostId);
        Set<Long> active = userService.lockActiveUsers(userIds);
        if (!active.contains(hostId)) {
            throw new BusinessException(CommonErrorCode.UNAUTHENTICATED);
        }
        if (!active.containsAll(memberIds)) {
            throw new BusinessException(RecruitmentErrorCode.RECRUITMENT_MEMBER_UNAVAILABLE);
        }
    }
}
