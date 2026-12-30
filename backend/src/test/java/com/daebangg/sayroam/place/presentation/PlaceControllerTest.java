package com.daebangg.sayroam.place.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshCookieProperties;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshTokenCookie;
import com.daebangg.sayroam.global.security.ActiveAccountJwtConverter;
import com.daebangg.sayroam.global.security.SecurityConfig;
import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.application.dto.PlaceSearchQuery;
import com.daebangg.sayroam.place.application.service.PlaceService;
import com.daebangg.sayroam.place.domain.Coordinate;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.domain.PlaceKeyword;
import com.daebangg.sayroam.place.domain.PlaceSource;
import com.daebangg.sayroam.place.presentation.controller.PlaceController;
import com.daebangg.sayroam.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PlaceController.class)
@Import({SecurityConfig.class, RefreshTokenCookie.class})
@EnableConfigurationProperties(RefreshCookieProperties.class)
class PlaceControllerTest {
    private static final Long USER_ID = 1L;
    private static final String LATITUDE = "35.1587";
    private static final String LONGITUDE = "129.1604";

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PlaceService placeService;

    @MockitoBean
    JwtDecoder accessTokenDecoder;

    @MockitoBean
    ActiveAccountJwtConverter accountConverter;

    @Test
    void 검색하면_200과_검색_결과를_응답한다() throws Exception {
        // given
        given(placeService.search(searchQuery("해운대")))
                .willReturn(List.of(new PlaceSearchItem(
                        PlaceSource.TOUR, "142785", "해운대 호텔", PlaceCategory.LODGING, null,
                        new BigDecimal("35.1587"), new BigDecimal("129.1604"), null),
                new PlaceSearchItem(PlaceSource.STORE, "MA01", "해운대 카페", PlaceCategory.RESTAURANT, "부산",
                        new BigDecimal("35.1588"), new BigDecimal("129.1605"), "https://example.com/a.jpg")));

        // when & then
        mvc.perform(searchRequest()
                        .param("query", "해운대")
                        .with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places.length()").value(2))
                .andExpect(jsonPath("$.places[0].source").value("TOUR"))
                .andExpect(jsonPath("$.places[0].sourceId").value("142785"))
                .andExpect(jsonPath("$.places[0].name").value("해운대 호텔"))
                .andExpect(jsonPath("$.places[0].category").value("LODGING"))
                .andExpect(jsonPath("$.places[0].address").isEmpty())
                .andExpect(jsonPath("$.places[0].latitude").value(35.1587))
                .andExpect(jsonPath("$.places[0].longitude").value(129.1604))
                .andExpect(jsonPath("$.places[0].thumbnailUrl").value(nullValue()))
                .andExpect(jsonPath("$.places[1].source").value("STORE"))
                .andExpect(jsonPath("$.places[1].thumbnailUrl").value("https://example.com/a.jpg"));
    }

    @Test
    void 검색어_앞뒤_공백을_지우고_검색한다() throws Exception {
        // given
        given(placeService.search(searchQuery("해운대")))
                .willReturn(List.of());

        // when & then
        mvc.perform(searchRequest().param("query", "  해운대 ").with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.places.length()").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void 검색어가_비어_있으면_400과_에러_코드를_응답하고_검색하지_않는다(String query) throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", query).with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value("query"));

        then(placeService).shouldHaveNoInteractions();
    }

    @Test
    void 검색어가_없으면_400을_응답하고_검색하지_않는다() throws Exception {
        // when & then
        mvc.perform(searchRequest().with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("query"));

        then(placeService).shouldHaveNoInteractions();
    }

    @Test
    void 검색어가_100자를_넘으면_400을_응답하고_검색하지_않는다() throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", "가".repeat(101)).with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("query"));

        then(placeService).shouldHaveNoInteractions();
    }

    @Test
    void 앞뒤_공백을_지운_검색어로_길이를_검사한다() throws Exception {
        // given
        String query = "가".repeat(100);
        given(placeService.search(searchQuery(query)))
                .willReturn(List.of());

        // when & then
        mvc.perform(searchRequest().param("query", "  " + query + "  ").with(login()))
                .andExpect(status().isOk());

        then(placeService).should().search(searchQuery(query));
    }

    @ParameterizedTest
    @ValueSource(strings = {"latitude", "longitude"})
    void 지도_중심_좌표가_하나라도_없으면_400을_응답하고_검색하지_않는다(String missing) throws Exception {
        // given
        String given = missing.equals("latitude") ? "longitude" : "latitude";

        // when & then
        mvc.perform(get("/api/places").param("query", "해운대").param(given, "35").with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(missing));

        then(placeService).shouldHaveNoInteractions();
    }

    @ParameterizedTest
    @CsvSource({
            "90.0000001, 129, latitude",
            "-90.0000001, 129, latitude",
            "35, 180.0000001, longitude",
            "35, -180.0000001, longitude",
            "abc, 129, latitude"
    })
    void 좌표가_범위를_벗어나거나_숫자가_아니면_400을_응답하고_검색하지_않는다(
            String latitude, String longitude, String field) throws Exception {
        // when & then
        mvc.perform(get("/api/places").param("query", "해운대")
                        .param("latitude", latitude).param("longitude", longitude).with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        then(placeService).shouldHaveNoInteractions();
    }

    // 범위 안의 값이라도 소수 자릿수가 지나치게 길면 SQL로 바꿀 때 메모리를 고갈시킬 수 있다.
    @ParameterizedTest
    @CsvSource({
            "1E-2000000000, 129, latitude",
            "35, 1E-2000000000, longitude",
            "0E-2000000000, 129, latitude",
            "1E+2000000000, 129, latitude"
    })
    void 지수_표기로_자릿수가_지나치게_긴_좌표는_400을_응답하고_검색하지_않는다(
            String latitude, String longitude, String field) throws Exception {
        // when & then
        mvc.perform(get("/api/places").param("query", "해운대")
                        .param("latitude", latitude).param("longitude", longitude).with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value(field));

        then(placeService).shouldHaveNoInteractions();
    }

    @Test
    void 로그인하지_않으면_401을_응답하고_검색하지_않는다() throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", "해운대"))
                .andExpect(status().isUnauthorized());

        then(placeService).shouldHaveNoInteractions();
    }

    private MockHttpServletRequestBuilder searchRequest() {
        return get("/api/places").param("latitude", LATITUDE).param("longitude", LONGITUDE);
    }

    private PlaceSearchQuery searchQuery(String keyword) {
        return new PlaceSearchQuery(new PlaceKeyword(keyword),
                new Coordinate(new BigDecimal(LATITUDE), new BigDecimal(LONGITUDE)));
    }

    private RequestPostProcessor login() {
        AuthenticatedAccount account = new AuthenticatedAccount(USER_ID, "user@example.com", "여행자", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
