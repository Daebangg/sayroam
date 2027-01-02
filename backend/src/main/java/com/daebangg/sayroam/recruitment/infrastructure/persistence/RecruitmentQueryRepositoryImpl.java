package com.daebangg.sayroam.recruitment.infrastructure.persistence;

import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentApplicationResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentChatResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentSummaryResult;
import com.daebangg.sayroam.recruitment.application.dto.TravelStyleAnswerResult;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentApplication;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.travelstyle.domain.TravelStyleItem;
import com.daebangg.sayroam.user.domain.Gender;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class RecruitmentQueryRepositoryImpl implements RecruitmentQueryRepository {
    private static final String POSTS = """
            select r, d.name, h.nickname, h.profileImageUrl, h.birthDate, h.gender
            from Recruitment r
            join Destination d on d.id = r.destinationId
            join User h on h.id = r.hostId and h.deletedAt is null
            where r.deleted = false
            """;
    private static final String APPLICATIONS = """
            select a.id, r.id, c.roomId, a.messageId, a.outcomeMessageId, c.guestId, u.nickname, u.profileImageUrl,
                   u.birthDate, u.gender, a.status, r.tripId, r.period.endDate
            from RecruitmentApplication a join a.chat c
            join Recruitment r on r.id = c.recruitmentId and r.deleted = false
            join User u on u.id = c.guestId and u.deletedAt is null
            join User h on h.id = r.hostId and h.deletedAt is null
            where (r.hostId = :userId or c.guestId = :userId)
            """;
    private static final String FILTER = """
            and (:destinationId is null or r.destinationId = :destinationId)
            and (:startDate is null or r.period.endDate >= :startDate)
            and (:endDate is null or r.period.startDate <= :endDate)
            and (:keyword = '' or locate(:keyword, r.title) > 0 or locate(:keyword, r.description) > 0)
            """;
    private static final String NEWEST = " order by r.id desc";
    private static final String RECOMMENDED = """
            and r.hostId <> :userId and d.active = true
            and r.tripId is null and r.period.endDate >= :today and r.memberCount < r.capacity
            and not exists (select m.id from RecruitmentMember m
                            where m.recruitment = r and m.userId = :userId and m.status in (JOINED, REMOVED))
            order by abs(r.travelStyle.planning - :planning) + abs(r.travelStyle.dailyPace - :pace)
                   + abs(r.travelStyle.timeTogether - :together) + abs(r.travelStyle.spending - :spending),
                     r.id desc
            """;

    private final EntityManager entityManager;
    private final JdbcTemplate jdbc;

    @Override
    public Optional<RecruitmentDetailResult> findDetail(@Nullable Long userId, long recruitmentId, LocalDate today) {
        PostRow row = entityManager.createQuery(POSTS + " and r.id = :id", PostRow.class)
                .setParameter("id", recruitmentId).getSingleResultOrNull();
        if (row == null) return Optional.empty();
        RecruitmentDetailResult.Viewer viewer = userId == null ? null : findViewer(userId, recruitmentId);
        return Optional.of(RecruitmentDetailResult.from(row.post(), row.summary(today), viewer, today));
    }

    // 모집 참여와 채팅방 참여는 별개다. 실제로 참여 중인 방과 여행만 연결한다.
    @Override
    public RecruitmentDetailResult.@Nullable Viewer findViewer(long userId, long recruitmentId) {
        return jdbc.query("""
                select u.birth_date, u.gender, m.status as member_status,
                       a.id is not null as pending, guest.status = 'KICKED' as kicked,
                       case when guest.status = 'JOINED' and chat.status = 'ACTIVE' then chat.id end as room_id,
                       case when traveler.status = 'JOINED' then t.id end as trip_id
                from recruitment r
                join users u on u.id = ? and u.deleted_at is null
                left join recruitment_member m on m.recruitment_id = r.id and m.user_id = u.id
                left join recruitment_chat c on c.recruitment_id = r.id and c.guest_id = u.id
                left join room chat on chat.id = c.room_id and chat.room_type = 'COMPANION'
                left join room_member guest on guest.room_id = chat.id and guest.user_id = u.id
                left join recruitment_application a on a.pending_room_id = c.room_id
                left join trip t on t.id = r.trip_id
                left join room_member traveler on traveler.room_id = t.room_id and traveler.user_id = u.id
                where r.id = ? and r.deleted = false
                """, (rs, index) -> {
            String gender = rs.getString("gender");
            String status = rs.getString("member_status");
            return new RecruitmentDetailResult.Viewer(userId, rs.getObject("birth_date", LocalDate.class),
                    gender == null ? null : Gender.valueOf(gender),
                    status == null ? null : RecruitmentMember.Status.valueOf(status),
                    rs.getBoolean("pending"), rs.getBoolean("kicked"),
                    rs.getObject("room_id", Long.class), rs.getObject("trip_id", Long.class));
        }, userId, recruitmentId).stream().findFirst().orElse(null);
    }

    @Override
    public Optional<RecruitmentChatResult> findChat(long userId, long roomId, LocalDate today) {
        return jdbc.query("""
                select c.recruitment_id, c.guest_id, u.nickname, u.profile_image_url, u.birth_date, u.gender,
                       a.id as application_id, a.message_id, a.outcome_message_id, a.status
                from recruitment_chat c
                join recruitment r on r.id = c.recruitment_id and r.deleted = false
                join room chat on chat.id = c.room_id and chat.room_type = 'COMPANION'
                join users u on u.id = c.guest_id and u.deleted_at is null
                left join recruitment_application a on a.room_id = c.room_id
                where c.room_id = ? and (r.host_id = ? or c.guest_id = ?)
                order by a.id desc limit 1
                """, (rs, index) -> {
            long recruitmentId = rs.getLong("recruitment_id");
            RecruitmentProfileResult guest = ProfileRow.read(rs, "guest_id").result(today);
            Long applicationId = rs.getObject("application_id", Long.class);
            RecruitmentApplicationResult application = applicationId == null ? null :
                    new RecruitmentApplicationResult(applicationId, recruitmentId, roomId,
                            rs.getObject("message_id", Long.class), rs.getObject("outcome_message_id", Long.class),
                            guest, RecruitmentApplication.Status.valueOf(rs.getString("status")));
            return new ChatRow(recruitmentId, guest, application);
        }, roomId, userId, userId).stream().findFirst().flatMap(row ->
                findDetail(row.guest().userId(), row.recruitmentId(), today)
                        .map(detail -> row.result(userId, roomId, detail)));
    }

    private record ChatRow(long recruitmentId, RecruitmentProfileResult guest,
                           @Nullable RecruitmentApplicationResult application) {
        RecruitmentChatResult result(long userId, long roomId, RecruitmentDetailResult detail) {
            return new RecruitmentChatResult(roomId, detail.recruitment(), guest,
                    userId == detail.recruitment().host().userId(), detail.participation(), application);
        }
    }

    @Override
    public Optional<RecruitmentApplicationResult> findApplication(long userId, long applicationId, LocalDate today) {
        ApplicationRow row = applications(userId, " and a.id = :id").setParameter("id", applicationId)
                .getSingleResultOrNull();
        return Optional.ofNullable(row).map(application -> application.result(today));
    }

    @Override
    public List<RecruitmentApplicationResult> findReceivedApplications(long hostId, long recruitmentId, LocalDate today) {
        return applications(hostId, " and r.hostId = :userId and r.id = :id order by a.id desc")
                .setParameter("id", recruitmentId).getResultList().stream().map(row -> row.result(today)).toList();
    }

    @Override
    public List<RecruitmentApplicationResult> findSentApplications(long userId, LocalDate today) {
        return applications(userId, " and c.guestId = :userId order by a.id desc")
                .getResultList().stream().map(row -> row.result(today)).toList();
    }

    private TypedQuery<ApplicationRow> applications(long userId, String scope) {
        return entityManager.createQuery(APPLICATIONS + scope, ApplicationRow.class).setParameter("userId", userId);
    }

    private record ApplicationRow(long id, long recruitmentId, long roomId, @Nullable Long messageId,
                                  @Nullable Long outcomeMessageId, long guestId, String nickname,
                                  @Nullable String profileImageUrl, @Nullable LocalDate birthDate,
                                  @Nullable Gender gender, RecruitmentApplication.Status status,
                                  @Nullable Long tripId, LocalDate endDate) {
        RecruitmentApplicationResult result(LocalDate today) {
            return new RecruitmentApplicationResult(id, recruitmentId, roomId, messageId, outcomeMessageId,
                    new ProfileRow(guestId, nickname, profileImageUrl, birthDate, gender).result(today),
                    status.effective(tripId != null, endDate.isBefore(today)));
        }
    }

    @Override
    public RecruitmentPageResult findAll(FindRecruitmentsQuery query, LocalDate today) {
        return page(posts(NEWEST), query, today);
    }

    @Override
    public RecruitmentPageResult findByHostId(long hostId, FindRecruitmentsQuery query, LocalDate today) {
        return page(posts(" and r.hostId = :hostId" + NEWEST).setParameter("hostId", hostId), query, today);
    }

    @Override
    public RecruitmentPageResult findJoined(long userId, FindRecruitmentsQuery query, LocalDate today) {
        return page(posts("""
                and exists (select m.id from RecruitmentMember m
                            where m.recruitment = r and m.userId = :userId and m.status = JOINED)
                """ + NEWEST).setParameter("userId", userId), query, today);
    }

    @Override
    public RecruitmentPageResult findRecommended(long userId, FindRecruitmentsQuery query, LocalDate today) {
        Map<String, Integer> style = findTravelStyleAnswers(userId).stream()
                .collect(Collectors.toMap(TravelStyleAnswerResult::code, TravelStyleAnswerResult::score));
        if (!style.keySet().containsAll(TravelStyleItem.MATCHING_CODES)) {
            return new RecruitmentPageResult(List.of(), false);
        }
        return page(posts(RECOMMENDED).setParameter("userId", userId).setParameter("today", today)
                .setParameter("planning", style.get("planning")).setParameter("pace", style.get("daily-pace"))
                .setParameter("together", style.get("time-together")).setParameter("spending", style.get("spending")),
                query, today);
    }

    private TypedQuery<PostRow> posts(String scopeAndOrder) {
        return entityManager.createQuery(POSTS + FILTER + scopeAndOrder, PostRow.class);
    }

    private RecruitmentPageResult page(TypedQuery<PostRow> posts, FindRecruitmentsQuery query, LocalDate today) {
        long offset = (long) query.page() * query.size();
        if (offset > Integer.MAX_VALUE) return new RecruitmentPageResult(List.of(), false);
        List<PostRow> rows = posts.setParameter("destinationId", query.destinationId())
                .setParameter("startDate", query.startDate()).setParameter("endDate", query.endDate())
                .setParameter("keyword", query.keyword() == null ? "" : query.keyword().strip())
                .setFirstResult((int) offset).setMaxResults((int) Math.min(Integer.MAX_VALUE, query.size() + 1L))
                .getResultList();
        List<RecruitmentSummaryResult> summaries = rows.stream().limit(query.size())
                .map(row -> row.summary(today)).toList();
        return new RecruitmentPageResult(summaries, rows.size() > query.size());
    }

    @Override
    public List<RecruitmentMemberResult> findMembersForHost(long hostId, long recruitmentId) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        return jdbc.query("""
                select u.id, u.nickname, u.profile_image_url, host.room_id, u.birth_date, u.gender
                from recruitment r
                join recruitment_member m on m.recruitment_id = r.id and m.status = 'JOINED'
                join users u on u.id = m.user_id and u.deleted_at is null
                left join recruitment_chat c on c.recruitment_id = r.id and c.guest_id = u.id
                left join room chat on chat.id = c.room_id and chat.room_type = 'COMPANION' and chat.status = 'ACTIVE'
                left join room_member host on host.room_id = chat.id and host.user_id = r.host_id and host.status = 'JOINED'
                where r.host_id = ? and r.id = ? and r.deleted = false
                order by m.id
                """, (rs, index) -> {
            ProfileRow profile = ProfileRow.read(rs, "id");
            return new RecruitmentMemberResult(profile.result(today), rs.getObject("room_id", Long.class));
        }, hostId, recruitmentId);
    }

    @Override
    public List<RecruitmentProfileResult> findMemberProfiles(long userId, long recruitmentId) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        return entityManager.createQuery("""
                select u.id, u.nickname, u.profileImageUrl, u.birthDate, u.gender
                from Recruitment r
                join RecruitmentMember me on me.recruitment = r and me.userId = :userId and me.status = JOINED
                join User u on u.id = r.hostId or exists (
                    select m.id from RecruitmentMember m
                    where m.recruitment = r and m.userId = u.id and m.status = JOINED)
                where r.id = :id and r.deleted = false and u.deletedAt is null
                order by case when u.id = r.hostId then 0 else 1 end, u.id
                """, ProfileRow.class)
                .setParameter("userId", userId).setParameter("id", recruitmentId).getResultList()
                .stream().map(row -> row.result(today)).toList();
    }

    @Override
    public List<TravelStyleAnswerResult> findTravelStyleAnswers(long userId) {
        return entityManager.createQuery("""
                select q.code, a.score
                from UserTravelStyle a join a.item q
                where a.userId = :userId and q.active = true and q.code in :codes
                order by q.sortOrder, q.id
                """, TravelStyleAnswerResult.class)
                .setParameter("userId", userId).setParameter("codes", TravelStyleItem.MATCHING_CODES).getResultList();
    }

    private record ProfileRow(long userId, String nickname, @Nullable String profileImageUrl,
                              @Nullable LocalDate birthDate, @Nullable Gender gender) {
        static ProfileRow read(ResultSet rs, String idColumn) throws SQLException {
            String gender = rs.getString("gender");
            return new ProfileRow(rs.getLong(idColumn), rs.getString("nickname"), rs.getString("profile_image_url"),
                    rs.getObject("birth_date", LocalDate.class), gender == null ? null : Gender.valueOf(gender));
        }

        RecruitmentProfileResult result(LocalDate today) {
            Integer ageDecade = birthDate == null ? null : Period.between(birthDate, today).getYears() / 10 * 10;
            return new RecruitmentProfileResult(userId, nickname, profileImageUrl, ageDecade, gender);
        }
    }

    private record PostRow(Recruitment post, String destinationName, String nickname, @Nullable String profileImageUrl,
                           @Nullable LocalDate birthDate, @Nullable Gender gender) {
        RecruitmentSummaryResult summary(LocalDate today) {
            RecruitmentProfileResult host = new ProfileRow(post.getHostId(), nickname, profileImageUrl,
                    birthDate, gender).result(today);
            return RecruitmentSummaryResult.from(post, destinationName, host, today);
        }
    }
}
