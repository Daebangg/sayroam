package com.daebangg.sayroam.recruitment.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.destination.infrastructure.persistence.DestinationJpaRepository;
import com.daebangg.sayroam.recruitment.application.port.out.RecruitmentQueryRepository;
import com.daebangg.sayroam.recruitment.domain.Recruitment;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMember;
import com.daebangg.sayroam.recruitment.domain.RecruitmentMemberRepository;
import com.daebangg.sayroam.recruitment.domain.RecruitmentRepository;
import com.daebangg.sayroam.room.application.service.RoomService;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.trip.application.dto.TripSummaryResult;
import com.daebangg.sayroam.trip.application.service.TripService;
import com.daebangg.sayroam.user.domain.Role;
import com.daebangg.sayroam.user.domain.User;
import com.daebangg.sayroam.user.infrastructure.persistence.UserJpaRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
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

    @MockitoBean
    RecruitmentRepository recruitmentRepository;

    @MockitoBean
    RecruitmentMemberRepository recruitmentMemberRepository;

    @MockitoBean
    RecruitmentQueryRepository recruitmentQueryRepository;

    @Test
    void 확정_API를_호출하면_방장과_수락된_회원이_같은_여행에_참여한다() throws Exception {
        Long hostId = userRepository.save(User.builder().nickname("방장").role(Role.USER).build()).getId();
        Long guestId = userRepository.save(User.builder().nickname("동행").role(Role.USER).build()).getId();
        Long destinationId = destinationRepository.findActiveByName("제주").getFirst().getId();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Seoul"));
        TravelPeriod period = new TravelPeriod(today.plusDays(3), today.plusDays(5));
        Recruitment recruitment = Recruitment.builder().id(42L).hostId(hostId).destinationId(destinationId)
                .period(period).capacity(4).title("함께 가요").description("제주 여행")
                .travelStyle(Map.of("planning", 1, "daily-pace", 2, "time-together", 3, "spending", 4))
                .today(today).build();
        RecruitmentMember guest = RecruitmentMember.join(recruitment, hostId, guestId, null, today);
        given(recruitmentRepository.findByIdForUpdate(42L)).willReturn(Optional.of(recruitment));
        given(recruitmentMemberRepository.findAllByRecruitmentIdAndStatus(42L, RecruitmentMember.Status.JOINED))
                .willReturn(List.of(guest));
        AuthenticatedAccount account = new AuthenticatedAccount(hostId, "host@example.com", "방장", null, Role.USER, 0L);

        mvc.perform(post("/api/recruitments/42/trip")
                        .with(authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripId").value(recruitment.getTripId()));

        TripSummaryResult trip = tripService.find(guestId, recruitment.getTripId());
        assertThat(trip.destinationId()).isEqualTo(destinationId);
        assertThat(trip.period()).isEqualTo(period);
        assertThat(roomService.findJoinedUserIds(trip.roomId())).containsExactlyInAnyOrder(hostId, guestId);
    }
}
