package com.daebangg.sayroam.recruitment.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.trip.application.dto.TripSummaryResult;
import com.daebangg.sayroam.trip.application.service.TripService;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@TestPropertySource(properties = "app.recruitment.enabled=true")
@Transactional
class RecruitmentConfirmationTest extends DatabaseIntegrationTest {
    @Autowired
    MockMvc mvc;

    @Autowired
    UserJpaRepository userRepository;

    @Autowired
    DestinationJpaRepository destinationRepository;

    @Autowired
    TripService tripService;

    @Autowired
    RoomService roomService;

    @Autowired
    RecruitmentService recruitmentService;

    @Autowired
    EntityManager entityManager;

    @Test
    void 확정_API를_호출하면_방장과_수락된_회원이_같은_여행에_참여한다() throws Exception {
        Long hostId = userRepository.save(User.builder().nickname("방장").role(Role.USER).build()).getId();
        Long guestId = userRepository.save(User.builder().nickname("동행").role(Role.USER).build()).getId();
        Long destinationId = destinationRepository.findActiveByName("제주").getFirst().getId();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        TravelPeriod period = new TravelPeriod(today.plusDays(3), today.plusDays(5));
        SaveRecruitmentCommand command = new SaveRecruitmentCommand(destinationId, period.startDate(), period.endDate(),
                4, null, null, null, "함께 가요", "제주 여행",
                Map.of("planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4));
        long postId = recruitmentService.create(hostId, command).recruitment().recruitmentId();
        recruitmentService.addMember(hostId, postId, guestId);
        entityManager.flush();
        entityManager.clear();
        AuthenticatedAccount account = new AuthenticatedAccount(hostId, "host@example.com", "방장", null, Role.USER, 0L);

        mvc.perform(post("/api/recruitments/{id}/trip", postId)
                        .with(authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripId").isNumber());
        entityManager.flush();
        entityManager.clear();
        RecruitmentDetailResult detail = recruitmentService.find(guestId, postId);
        assertThat(detail.tripId()).isNotNull().isEqualTo(recruitmentService.find(hostId, postId).tripId());
        assertThat(recruitmentService.find(null, postId).tripId()).isNull();

        TripSummaryResult trip = tripService.find(guestId, detail.tripId());
        assertThat(trip.destinationId()).isEqualTo(destinationId);
        assertThat(trip.period()).isEqualTo(period);
        assertThat(roomService.findJoinedUserIds(trip.roomId())).containsExactlyInAnyOrder(hostId, guestId);
        roomService.leave(trip.roomId(), guestId);
        entityManager.flush();
        assertThat(recruitmentService.find(guestId, postId).tripId()).isNull();
    }
}
