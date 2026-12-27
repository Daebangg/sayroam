package com.daebangg.sayroam.companion.application.service;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.companion.application.dto.*;
import com.daebangg.sayroam.companion.application.port.out.CompanionQueryRepository;
import com.daebangg.sayroam.companion.domain.*;
import com.daebangg.sayroam.companion.domain.error.CompanionSearchErrorCode;
import com.daebangg.sayroam.companion.domain.event.CompanionMatchingRequested;
import com.daebangg.sayroam.destination.application.service.DestinationService;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.notification.application.dto.CreateNotificationCommand;
import com.daebangg.sayroam.notification.application.service.NotificationService;
import com.daebangg.sayroam.notification.domain.NotificationTargetType;
import com.daebangg.sayroam.notification.domain.NotificationType;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.user.application.service.UserService;
import com.daebangg.sayroam.user.domain.Gender;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class CompanionService {
    public static final int MAX_CANDIDATE_PAGE_SIZE = 100;
    private static final ZoneId KOREA_ZONE = ZoneId.of("Asia/Seoul");

    private final CompanionSearchRepository companionSearchRepository;
    private final CompanionRequestRepository companionRequestRepository;
    private final CompanionQueryRepository companionQueryRepository;
    private final CompanionMatchingJobRepository companionMatchingJobRepository;
    private final DestinationService destinationService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final RoomService roomService;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public CompanionSearchResult create(long userId, SaveCompanionSearchCommand command) {
        lockOwner(userId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        requireAvailableActiveSlot(userId, today);
        requireActiveDestination(command.destinationId());
        CompanionSearch search = CompanionSearch.builder()
                .today(today)
                .userId(userId)
                .destinationId(command.destinationId())
                .period(new TravelPeriod(command.startDate(), command.endDate()))
                .preferredGender(command.preferredGender())
                .preferredAgeRange(new AgeRange(command.preferredMinAge(), command.preferredMaxAge()))
                .title(command.title())
                .introduction(command.introduction())
                .showAge(command.showAge())
                .showGender(command.showGender())
                .build();
        search.updateTravelStyle(command.travelStyle() == null
                ? findTravelStyleAnswers(userId) : command.travelStyle());
        companionSearchRepository.save(search);
        enqueueMatching(search);
        return result(search, today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompanionSearchResult update(long userId, long id, SaveCompanionSearchCommand command) {
        lockOwner(userId);
        CompanionSearch search = findMineForUpdate(userId, id);
        requireActiveDestination(command.destinationId());
        LocalDate today = LocalDate.now(KOREA_ZONE);
        // 변경 전 이미 만료된 요청은 기존 사유를 보존한다.
        List<CompanionRequest> pending = companionRequestRepository.findPendingForUpdate(id);
        pending.forEach(request -> expireIfInvalid(request, today));
        if (command.travelStyle() != null) {
            search.updateTravelStyle(command.travelStyle());
        }
        search.requireCompleteTravelStyle();
        search.update(command.destinationId(), new TravelPeriod(command.startDate(), command.endDate()),
                command.preferredGender(), new AgeRange(command.preferredMinAge(), command.preferredMaxAge()),
                command.title(), command.introduction(), command.showAge(), command.showGender(), today);
        companionSearchRepository.flush();
        pending.forEach(request -> expireIfInvalid(request, today));
        if (search.canMatch(today)) enqueueMatching(search);
        return result(search, today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(long userId, long searchId) {
        lockOwner(userId);
        CompanionSearch search = findMineForUpdate(userId, searchId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        search.delete(today);
        companionRequestRepository.findPendingForUpdate(searchId)
                .forEach(request -> expireIfInvalid(request, today));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompanionSearchResult changeStatus(long userId, long id, CompanionSearchStatus status) {
        lockOwner(userId);
        CompanionSearch search = findMineForUpdate(userId, id);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        boolean reopening = search.isReopening(status, today);
        if (reopening) {
            requireAvailableActiveSlot(userId, today);
            if (search.getDestinationId() != null) {
                requireActiveDestination(search.getDestinationId());
            }
        }
        if (status == CompanionSearchStatus.CLOSED) {
            companionRequestRepository.findPendingForUpdate(id).forEach(request -> {
                expireIfInvalid(request, today);
                request.expireIfUnavailable(ExpirationReason.RECRUITMENT_CLOSED);
            });
        }
        search.changeStatus(status, today);
        companionSearchRepository.flush();
        if (reopening) {
            enqueueMatching(search);
        }
        return result(search, today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompanionRequestResult send(long userId, long searchId, long candidateSearchId) {
        long candidateOwner = companionSearchRepository.findOwnerId(candidateSearchId).orElseThrow(this::searchNotFound);
        lockMembers(userId, candidateOwner);
        CompanionSearch mine;
        CompanionSearch other;
        if (searchId <= candidateSearchId) {
            mine = findMineForUpdate(userId, searchId);
            other = lockSearch(candidateSearchId);
        } else {
            other = lockSearch(candidateSearchId);
            mine = findMineForUpdate(userId, searchId);
        }
        Optional<CompanionRequest> existing = companionRequestRepository.findBySearchPairForUpdate(
                Math.min(searchId, candidateSearchId), Math.max(searchId, candidateSearchId));
        LocalDate today = LocalDate.now(KOREA_ZONE);
        if (existing.isPresent()) {
            CompanionRequest request = existing.get();
            expireIfInvalid(request, today);
            return result(request, userId, today);
        }
        if (!eligible(mine, other, today)) {
            throw new BusinessException(CompanionSearchErrorCode.COMPANION_CANDIDATE_UNAVAILABLE);
        }
        CompanionRequest request = companionRequestRepository.save(mine.requestTo(userId, other, today));
        notify(request.getReceiverId(), request, NotificationType.COMPANION_REQUEST, "You received a Roam Mate request.");
        return result(request, userId, today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompanionRequestResult respond(long userId, long requestId, CompanionRequest.Decision decision) {
        List<Long> searchIds = lockRequestParticipantsAndSearches(userId, requestId);
        // 단건 요청을 먼저 잠그지 않고, 두 모집의 대기 요청을 ID 순으로 함께 잠근다.
        List<CompanionRequest> pending = companionRequestRepository.findPendingForUpdate(searchIds);
        CompanionRequest request = ownedRequest(userId, requestId);
        LocalDate today = LocalDate.now(KOREA_ZONE);
        ExpirationReason reason = expirationReason(request, today);
        if (request.isPending() && reason == null && decision == CompanionRequest.Decision.ACCEPTED) {
            pending.stream().filter(other -> !other.getId().equals(requestId))
                    .forEach(other -> expireIfInvalid(other, today));
        }
        if (request.respond(userId, decision, reason, today, LocalDateTime.now(ZoneOffset.UTC))) {
            boolean accepted = decision == CompanionRequest.Decision.ACCEPTED;
            if (accepted) {
                completeAcceptance(request, pending);
            }
            notify(request.getSenderId(), request,
                    accepted ? NotificationType.COMPANION_ACCEPTED : NotificationType.COMPANION_REJECTED,
                    accepted ? "Your Roam Mate request was accepted." : "Your Roam Mate request was declined.");
        }
        return result(request, userId, today);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CompanionRequestResult cancel(long userId, long requestId) {
        lockRequestParticipantsAndSearches(userId, requestId);
        CompanionRequest request = ownedRequest(userId, requestId);
        Instant now = Instant.now();
        LocalDate today = LocalDate.ofInstant(now, KOREA_ZONE);
        if (request.cancel(userId, today, LocalDateTime.ofInstant(now, ZoneOffset.UTC))) {
            // 채팅 연결 도입 전에 수락한 요청은 방이 없을 수 있다.
            if (request.getRoomId() != null) roomService.close(request.getRoomId());
            notify(request.otherMemberId(userId), request, NotificationType.COMPANION_CANCELLED,
                    "Your Roam Mate cancelled the match. You can reopen recruitment from My Recruitments.");
        }
        return result(request, userId, today);
    }

    private List<Long> lockRequestParticipantsAndSearches(long userId, long requestId) {
        long otherId = companionRequestRepository.findOtherMemberId(userId, requestId).orElseThrow(this::requestNotFound);
        lockMembers(userId, otherId);
        List<Long> searchIds = companionRequestRepository.findSearchIdsForMember(userId, requestId);
        if (searchIds.size() != 2) throw requestNotFound();
        searchIds.forEach(this::lockSearch);
        return searchIds;
    }

    private CompanionRequest ownedRequest(long userId, long requestId) {
        return companionRequestRepository.findAccessibleForUpdate(userId, requestId).orElseThrow(this::requestNotFound);
    }

    private void completeAcceptance(CompanionRequest request, List<CompanionRequest> pending) {
        Long roomId = roomService.createForCompanion();
        roomService.join(roomId, request.getSenderId());
        roomService.join(roomId, request.getReceiverId());
        request.linkRoom(roomId);
        // 수락된 요청의 expire()는 상태를 바꾸지 않는다.
        pending.forEach(other -> other.expireIfUnavailable(ExpirationReason.MATCH_CONFIRMED));
    }

    public List<CompanionSearchResult> findMine(long userId) {
        List<CompanionSearch> mine = companionSearchRepository.findByUserIdAndDeletedFalseOrderByIdDesc(userId);
        if (mine.isEmpty()) {
            return List.of();
        }
        Map<Long, CompanionMatchingJob> latest = companionMatchingJobRepository.findLatestBySearchIds(
                        mine.stream().map(CompanionSearch::getId).toList()).stream()
                .collect(Collectors.toMap(CompanionMatchingJob::getSearchId, job -> job));
        LocalDate today = LocalDate.now(KOREA_ZONE);
        return mine.stream().map(search -> CompanionSearchResult.from(search, today,
                search.matchingStatus(latest.get(search.getId()), today))).toList();
    }

    public CompanionMatchingStatusResult findMatchingStatus(long userId, long searchId) {
        CompanionSearch search = companionSearchRepository.findAccessible(userId, searchId)
                .orElseThrow(() -> new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND));
        CompanionSearchResult result = result(search, LocalDate.now(KOREA_ZONE));
        return new CompanionMatchingStatusResult(searchId, result.matchingRevision(), result.matchingStatus(),
                result.status());
    }

    public CompanionCandidateResult.Page findCandidates(long userId, long searchId, FindCompanionCandidatesQuery query) {
        validateCandidatePage(query.page(), query.size());
        CompanionSearch search = companionSearchRepository.findAccessible(userId, searchId)
                .orElseThrow(() -> new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND));
        LocalDate today = LocalDate.now(KOREA_ZONE);
        search.validateCandidateSearch(today);
        return queryCandidates(searchId, userId, search.getDestinationId(), search.getPeriod(),
                search.getPreferredGender(), search.getPreferredAgeRange(), query.titleQuery(), query.page(), query.size(), query.sort(),
                search.travelStyleAnswers(), today);
    }

    public CompanionCandidateResult.Page previewCandidates(long userId, PreviewCompanionCandidatesQuery query) {
        validateCandidatePage(query.page(), query.size());
        TravelPeriod period = new TravelPeriod(query.startDate(), query.endDate());
        AgeRange preferredAgeRange = new AgeRange(query.preferredMinAge(), query.preferredMaxAge());
        requireActiveDestination(query.destinationId());
        return queryCandidates(null, userId, query.destinationId(), period, query.preferredGender(), preferredAgeRange,
                query.titleQuery(), query.page(), query.size(), query.sort(),
                query.travelStyle() == null ? findTravelStyleAnswers(userId)
                        : new RecruitmentTravelStyle(query.travelStyle()).answers(), LocalDate.now(KOREA_ZONE));
    }

    public CompanionRequestResult find(long userId, long requestId) {
        CompanionRequest request = companionRequestRepository.findAccessible(userId, requestId).orElseThrow(this::requestNotFound);
        return result(request, userId, LocalDate.now(KOREA_ZONE));
    }

    public List<CompanionRequestResult> list(long userId, long searchId, @Nullable CompanionRequestStatus status) {
        companionSearchRepository.findAccessible(userId, searchId).orElseThrow(this::searchNotFound);
        List<CompanionRequest> found = companionRequestRepository.findForSearch(searchId);
        if (found.isEmpty()) return List.of();
        List<Long> memberIds = found.stream().map(request -> request.otherMemberId(userId)).distinct().toList();
        Map<Long, CompanionRequestResult.MemberProfile> profiles = companionQueryRepository.findMemberProfiles(memberIds)
                .stream().collect(Collectors.toMap(CompanionRequestResult.MemberProfile::userId, profile -> profile));
        LocalDate today = LocalDate.now(KOREA_ZONE);
        return found.stream().map(request -> requestResult(request, userId,
                        profiles.get(request.otherMemberId(userId)), today))
                .filter(result -> status == null || result.status() == status).toList();
    }

    private CompanionCandidateResult.Page queryCandidates(Long searchId, long userId, long destinationId, TravelPeriod period,
                                                          Gender preferredGender, AgeRange preferredAgeRange,
                                                          String titleQuery, int page, int size, CompanionCandidateSort sort,
                                                          Map<String, Integer> myAnswers, LocalDate today) {
        String keyword = titleQuery == null ? "" : titleQuery.strip();
        if (keyword.codePointCount(0, keyword.length()) > CompanionSearch.MAX_TITLE_LENGTH) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (sort == CompanionCandidateSort.STYLE && !TravelStyleMatch.isComplete(myAnswers)) {
            throw new BusinessException(CompanionSearchErrorCode.TRAVEL_STYLE_REQUIRED);
        }
        CompanionQueryRepository.CandidateQuery query = new CompanionQueryRepository.CandidateQuery(
                searchId, userId, destinationId, period, preferredGender, preferredAgeRange, keyword, today,
                (long) page * size, size + 1, sort == CompanionCandidateSort.STYLE, myAnswers);
        List<CompanionCandidateResult> results = companionQueryRepository.findCandidates(query);
        boolean hasNext = results.size() > size;
        List<CompanionCandidateResult> pageResults = hasNext ? results.subList(0, size) : results;
        return new CompanionCandidateResult.Page(addTravelStyleMatches(pageResults, myAnswers), hasNext);
    }

    private List<CompanionCandidateResult> addTravelStyleMatches(List<CompanionCandidateResult> results,
                                                                 Map<String, Integer> myAnswers) {
        if (results.isEmpty() || !TravelStyleMatch.isComplete(myAnswers)) {
            return results;
        }
        List<CompanionCandidateResult> enriched = new ArrayList<>();
        for (CompanionCandidateResult candidate : results) {
            Map<String, Integer> answers = candidate.travelStyle() == null ? Map.of() : candidate.travelStyle().answers();
            enriched.add(TravelStyleMatch.isComplete(answers)
                    ? candidate.withTravelStyleMatch(TravelStyleMatch.compare(myAnswers, answers)) : candidate);
        }
        return enriched;
    }

    private void validateCandidatePage(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_CANDIDATE_PAGE_SIZE) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    private Map<String, Integer> findTravelStyleAnswers(long userId) {
        return companionQueryRepository.findTravelStyleAnswers(List.of(userId)).stream()
                .collect(Collectors.toMap(TravelStyleAnswerResult::code, TravelStyleAnswerResult::score));
    }

    private CompanionSearchResult result(CompanionSearch search, LocalDate today) {
        CompanionMatchingJob latest = companionMatchingJobRepository.findLatestBySearchIds(List.of(search.getId())).stream()
                .findFirst().orElse(null);
        return CompanionSearchResult.from(search, today, search.matchingStatus(latest, today));
    }

    private CompanionRequestResult result(CompanionRequest request, long userId, LocalDate today) {
        CompanionRequestResult.MemberProfile profile = companionQueryRepository
                .findMemberProfiles(List.of(request.otherMemberId(userId))).stream().findFirst().orElse(null);
        return requestResult(request, userId, profile, today);
    }

    private CompanionRequestResult requestResult(CompanionRequest request, long userId,
                                                 CompanionRequestResult.@Nullable MemberProfile profile,
                                                 LocalDate today) {
        return CompanionRequestResult.from(request, userId, profile, today, expirationReason(request, today));
    }

    private void enqueueMatching(CompanionSearch search) {
        CompanionMatchingJob job = companionMatchingJobRepository.save(new CompanionMatchingJob(search, LocalDateTime.now(ZoneOffset.UTC)));
        eventPublisher.publishEvent(new CompanionMatchingRequested(job.getId()));
    }

    private CompanionSearch findMineForUpdate(long userId, long searchId) {
        return companionSearchRepository.findAccessibleForUpdate(userId, searchId)
                .orElseThrow(() -> new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND));
    }

    private void lockOwner(long userId) {
        // 신규 등록과 상태 변경은 회원 → 모집 순으로 잠가 같은 회원의 활성 개수 변경을 직렬화한다.
        if (!userService.lockActiveUsers(List.of(userId)).contains(userId)) {
            throw new BusinessException(CommonErrorCode.UNAUTHENTICATED);
        }
    }

    private void lockMembers(long memberId, long otherId) {
        // 모집 종료와 같은 회원 → 모집/요청 순서를 지키고, 교차 요청은 작은 회원 ID부터 잠근다.
        userService.lockActiveUsers(List.of(memberId, otherId));
    }

    private CompanionSearch lockSearch(long searchId) {
        return companionSearchRepository.findByIdForUpdate(searchId).orElseThrow(this::searchNotFound);
    }

    private void requireAvailableActiveSlot(long userId, LocalDate today) {
        // MySQL의 첫 일반 조회가 회원 잠금 획득 후 실행되도록 다른 조회보다 먼저 검사한다.
        CompanionSearch.validateActiveSearchCount(companionSearchRepository.countActiveSearches(userId, today));
    }

    private void requireActiveDestination(Long destinationId) {
        if (!destinationService.isAvailable(destinationId)) {
            throw new BusinessException(CompanionSearchErrorCode.DESTINATION_UNAVAILABLE);
        }
    }

    private void expireIfInvalid(CompanionRequest request, LocalDate today) {
        if (request.isPending()) {
            request.expireIfUnavailable(expirationReason(request, today));
        }
    }

    private boolean eligible(CompanionSearch source, CompanionSearch other, LocalDate today) {
        return source.canMatch(today)
                && destinationService.isAvailable(source.getDestinationId())
                && companionQueryRepository.isMatchingCandidate(CompanionCandidateMatchQuery.from(source, today, other.getId()));
    }

    private @Nullable ExpirationReason expirationReason(CompanionRequest request, LocalDate today) {
        ExpirationReason reason = request.expirationReason(today);
        if (reason != null || !request.isPending()) return reason;
        if (!destinationService.isAvailable(request.matchingDestinationId())) {
            return ExpirationReason.DESTINATION_UNAVAILABLE;
        }
        return companionQueryRepository.isMatchingCandidate(CompanionCandidateMatchQuery.from(request, today))
                ? null : ExpirationReason.CONDITIONS_CHANGED;
    }

    private void notify(long memberId, CompanionRequest request, NotificationType type, String content) {
        notificationService.createIfAbsent(new CreateNotificationCommand(memberId, type, NotificationTargetType.COMPANION_REQUEST,
                request.getId(), "companion-request:" + request.getId() + ":" + type.name(), content));
    }

    private BusinessException searchNotFound() {
        return new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND);
    }

    private BusinessException requestNotFound() {
        return new BusinessException(CompanionSearchErrorCode.COMPANION_REQUEST_NOT_FOUND);
    }
}
