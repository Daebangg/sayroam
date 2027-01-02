package com.daebangg.sayroam.recruitment.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.recruitment.application.dto.FindRecruitmentsQuery;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentDetailResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentMemberResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentPageResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentProfileResult;
import com.daebangg.sayroam.recruitment.application.dto.RecruitmentSummaryResult;
import com.daebangg.sayroam.recruitment.application.dto.SaveRecruitmentCommand;
import com.daebangg.sayroam.recruitment.application.service.RecruitmentService;
import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.domain.Gender;
import com.daebangg.sayroam.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
class RecruitmentControllerTest extends DatabaseIntegrationTest {
    private static final String POSTS = "/api/recruitments";
    private static final String POST = POSTS + "/42";
    private static final long USER = 7L;
    private static final LocalDate START = LocalDate.of(2030, 6, 1);
    private static final LocalDate END = START.plusDays(2);
    private static final RecruitmentProfileResult HOST = new RecruitmentProfileResult(USER, "방장", null);
    private static final RecruitmentProfileResult MEMBER = new RecruitmentProfileResult(8L, "동행", null);
    private static final Map<String, Integer> STYLE = Map.of("planning", 3, "daily-pace", 2,
            "time-together", 4, "spending", 1);
    private static final RecruitmentSummaryResult SUMMARY = new RecruitmentSummaryResult(42L, "제주 여행", "같이 가요",
            3L, "제주", START, END, 2, 4, 20, 30, Gender.FEMALE, STYLE, HOST, RecruitmentSummaryResult.Status.OPEN);
    private static final RecruitmentDetailResult DETAIL = new RecruitmentDetailResult(SUMMARY, "같이 가요",
            RecruitmentDetailResult.Participation.HOST, RecruitmentDetailResult.ChatAccess.OWN_POST, null, null);
    private static final String BODY = """
            {"destinationId":3,"startDate":"2030-06-01","endDate":"2030-06-03","capacity":4,
             "preferredMinAge":20,"preferredMaxAge":30,"preferredGender":"FEMALE","title":"제주 여행",
             "description":"같이 가요","travelStyle":{"planning":3,"daily-pace":2,"time-together":4,"spending":1}}
            """;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    RecruitmentService recruitmentService;

    @Test
    void 공개_목록은_필터와_기본_페이지를_전달한다() throws Exception {
        FindRecruitmentsQuery query = new FindRecruitmentsQuery(3L, START, END, "제주", 0, 20);
        given(recruitmentService.findAll(query)).willReturn(new RecruitmentPageResult(List.of(SUMMARY), true));

        mvc.perform(get(POSTS).param("destinationId", "3").param("startDate", START.toString())
                        .param("endDate", END.toString()).param("keyword", "제주"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recruitments[0].recruitmentId").value(42))
                .andExpect(jsonPath("$.recruitments[0].descriptionPreview").value("같이 가요"))
                .andExpect(jsonPath("$.recruitments[0].host.nickname").value("방장"))
                .andExpect(jsonPath("$.hasNext").value(true));
    }

    @Test
    void 상세_조회는_인증된_사용자만_ID를_전달한다() throws Exception {
        given(recruitmentService.find(null, 42L)).willReturn(new RecruitmentDetailResult(SUMMARY, "같이 가요",
                RecruitmentDetailResult.Participation.NONE, RecruitmentDetailResult.ChatAccess.LOGIN_REQUIRED, null, null));
        given(recruitmentService.find(USER, 42L)).willReturn(DETAIL);

        mvc.perform(get(POST).param("userId", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chatAccess").value("LOGIN_REQUIRED"))
                .andExpect(jsonPath("$.participation").value("NONE"));
        mvc.perform(get(POST).with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.participation").value("HOST"));
    }

    @Test
    void 작성글과_참여글과_추천은_각각_로그인한_회원의_조건으로_조회한다() throws Exception {
        FindRecruitmentsQuery query = new FindRecruitmentsQuery(null, null, null, null, 1, 5);
        RecruitmentPageResult page = new RecruitmentPageResult(List.of(SUMMARY), false);
        given(recruitmentService.findMine(USER, query)).willReturn(page);
        given(recruitmentService.findJoined(USER, query)).willReturn(page);
        given(recruitmentService.findRecommended(USER, query)).willReturn(page);

        for (String path : List.of("/me", "/joined", "/recommendations")) {
            mvc.perform(get(POSTS + path).with(login()).param("page", "1").param("size", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.recruitments[0].title").value("제주 여행"));
        }
        then(recruitmentService).should().findMine(USER, query);
        then(recruitmentService).should().findJoined(USER, query);
        then(recruitmentService).should().findRecommended(USER, query);
    }

    @Test
    void 개인별_목록과_멤버_조회와_변경은_인증이_필요하다() throws Exception {
        for (String path : List.of(POSTS + "/me", POSTS + "/joined", POSTS + "/recommendations",
                POST + "/members", POST + "/member-profiles")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
        mvc.perform(post(POSTS).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(put(POST).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(POST)).andExpect(status().isUnauthorized());
        mvc.perform(post(POST + "/trip")).andExpect(status().isUnauthorized());
        mvc.perform(delete(POST + "/members/me")).andExpect(status().isUnauthorized());
        mvc.perform(delete(POST + "/members/8")).andExpect(status().isUnauthorized());
        then(recruitmentService).shouldHaveNoInteractions();
    }

    @Test
    void 작성과_수정은_본문을_명령으로_변환해_상세를_반환한다() throws Exception {
        SaveRecruitmentCommand command = new SaveRecruitmentCommand(3L, START, END, 4, 20, 30, Gender.FEMALE,
                "제주 여행", "같이 가요", STYLE);
        given(recruitmentService.create(USER, command)).willReturn(DETAIL);
        given(recruitmentService.update(USER, 42L, command)).willReturn(DETAIL);

        mvc.perform(post(POSTS).with(login()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recruitment.recruitmentId").value(42))
                .andExpect(jsonPath("$.recruitment.travelStyle.planning").value(3));
        mvc.perform(put(POST).with(login()).contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("같이 가요"));
    }

    @Test
    void 잘못된_본문이나_조회조건은_서비스를_호출하지_않는다() throws Exception {
        mvc.perform(post(POSTS).with(login()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(put(POST).with(login()).contentType(MediaType.APPLICATION_JSON)
                        .content(BODY.replace("\"capacity\":4", "\"capacity\":1")))
                .andExpect(status().isBadRequest());
        mvc.perform(get(POSTS).param("page", "-1")).andExpect(status().isBadRequest());
        mvc.perform(get(POSTS + "/me").with(login()).param("size", "0")).andExpect(status().isBadRequest());
        then(recruitmentService).shouldHaveNoInteractions();
    }

    @Test
    void 삭제와_여행_확정에_방장과_모집글_ID를_전달한다() throws Exception {
        given(recruitmentService.confirm(USER, 42L)).willReturn(52L);
        mvc.perform(post(POST + "/trip").with(login()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tripId").value(52));
        mvc.perform(delete(POST).with(login())).andExpect(status().isNoContent());
        then(recruitmentService).should().delete(USER, 42L);
    }

    @Test
    void 방장용_명단에만_채팅방_ID를_포함한다() throws Exception {
        given(recruitmentService.findMembersForHost(USER, 42L))
                .willReturn(List.of(new RecruitmentMemberResult(MEMBER, 91L)));
        given(recruitmentService.findMemberProfiles(USER, 42L)).willReturn(List.of(HOST, MEMBER));

        mvc.perform(get(POST + "/members").with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members[0].member.userId").value(8))
                .andExpect(jsonPath("$.members[0].roomId").value(91));
        mvc.perform(get(POST + "/member-profiles").with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nickname").value("방장"))
                .andExpect(jsonPath("$[1].nickname").value("동행"))
                .andExpect(jsonPath("$[1].roomId").doesNotExist());
    }

    @Test
    void 관리_명단_권한이_없으면_403을_반환한다() throws Exception {
        given(recruitmentService.findMembersForHost(USER, 42L))
                .willThrow(new BusinessException(CommonErrorCode.ACCESS_DENIED));
        mvc.perform(get(POST + "/members").with(login())).andExpect(status().isForbidden());
    }

    @Test
    void 자진_탈퇴와_방장에_의한_퇴출을_구분한다() throws Exception {
        mvc.perform(delete(POST + "/members/me").with(login())).andExpect(status().isNoContent());
        then(recruitmentService).should().leave(USER, 42L);
        mvc.perform(delete(POST + "/members/8").with(login())).andExpect(status().isNoContent());
        then(recruitmentService).should().removeMember(USER, 42L, 8L);
    }

    @Test
    void 공개_조회와_보호된_명단의_명세를_분리하고_수동마감과_직접추가는_노출하지_않는다() throws Exception {
        String collection = "$.paths['/api/recruitments']";
        String detail = "$.paths['/api/recruitments/{recruitmentId}']";
        String members = "$.paths['/api/recruitments/{recruitmentId}/members']";
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/companion-candidates']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/companion-searches']").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/companion-requests/{requestId}']").doesNotExist())
                .andExpect(jsonPath(collection + ".get.parameters[*].name").value(containsInAnyOrder(
                        "destinationId", "startDate", "endDate", "keyword", "page", "size")))
                .andExpect(jsonPath(collection + ".get.tags[0]").value("Recruitment"))
                .andExpect(jsonPath(collection + ".get.security").doesNotExist())
                .andExpect(jsonPath(detail + ".get.operationId").value("getRecruitment"))
                .andExpect(jsonPath(detail + ".get.security").doesNotExist())
                .andExpect(jsonPath(detail + ".patch").doesNotExist())
                .andExpect(jsonPath(members + ".get.tags[0]").value("Recruitment"))
                .andExpect(jsonPath(members + ".get.security[0].bearerAuth").exists())
                .andExpect(jsonPath(members + ".post").doesNotExist());
    }

    private RequestPostProcessor login() {
        AuthenticatedAccount account = new AuthenticatedAccount(USER, "user@example.com", "방장", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
