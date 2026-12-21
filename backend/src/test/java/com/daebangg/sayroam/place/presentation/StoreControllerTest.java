package com.daebangg.sayroam.place.presentation;

import com.daebangg.sayroam.auth.domain.AuthenticatedAccount;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshCookieProperties;
import com.daebangg.sayroam.auth.presentation.cookie.RefreshTokenCookie;
import com.daebangg.sayroam.global.security.ActiveAccountJwtConverter;
import com.daebangg.sayroam.global.security.SecurityConfig;
import com.daebangg.sayroam.place.application.dto.PlaceSearchItem;
import com.daebangg.sayroam.place.application.service.StoreService;
import com.daebangg.sayroam.place.domain.PlaceCategory;
import com.daebangg.sayroam.place.presentation.controller.StoreController;
import com.daebangg.sayroam.user.domain.Role;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StoreController.class)
@Import({SecurityConfig.class, RefreshTokenCookie.class})
@EnableConfigurationProperties(RefreshCookieProperties.class)
class StoreControllerTest {
    private static final Long USER_ID = 1L;

    @Autowired
    MockMvc mvc;

    @MockitoBean
    StoreService storeService;

    @MockitoBean
    JwtDecoder accessTokenDecoder;

    @MockitoBean
    ActiveAccountJwtConverter accountConverter;

    @Test
    void 검색하면_200과_가게_목록을_응답한다() throws Exception {
        // given
        given(storeService.search("안국", 3L)).willReturn(List.of(new PlaceSearchItem(
                "MA0101202510A0009370", "비움안국", PlaceCategory.RESTAURANT, "서울특별시 종로구 북촌로4길 8",
                new BigDecimal("37.5789"), new BigDecimal("126.9861"))));

        // when & then
        mvc.perform(searchRequest().param("query", " 안국 ").param("destinationId", "3").with(login()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stores.length()").value(1))
                .andExpect(jsonPath("$.stores[0].sourceId").value("MA0101202510A0009370"))
                .andExpect(jsonPath("$.stores[0].name").value("비움안국"))
                .andExpect(jsonPath("$.stores[0].category").value("RESTAURANT"))
                .andExpect(jsonPath("$.stores[0].address").value("서울특별시 종로구 북촌로4길 8"))
                .andExpect(jsonPath("$.stores[0].latitude").value(37.5789))
                .andExpect(jsonPath("$.stores[0].longitude").value(126.9861));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void 검색어가_비어_있으면_400을_응답한다(String query) throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", query).param("destinationId", "3").with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.errors[0].field").value("query"));

        then(storeService).shouldHaveNoInteractions();
    }

    @Test
    void 검색어가_100자를_넘으면_400을_응답한다() throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", "가".repeat(101)).param("destinationId", "3").with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("query"));

        then(storeService).shouldHaveNoInteractions();
    }

    @Test
    void 여행지가_없으면_400을_응답한다() throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", "안국").with(login()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("destinationId"));

        then(storeService).shouldHaveNoInteractions();
    }

    @Test
    void 로그인하지_않으면_401을_응답한다() throws Exception {
        // when & then
        mvc.perform(searchRequest().param("query", "안국").param("destinationId", "3"))
                .andExpect(status().isUnauthorized());

        then(storeService).shouldHaveNoInteractions();
    }

    private MockHttpServletRequestBuilder searchRequest() {
        return get("/api/stores");
    }

    private RequestPostProcessor login() {
        AuthenticatedAccount account = new AuthenticatedAccount(USER_ID, "user@example.com", "여행자", null, Role.USER, 0L);
        return authentication(new UsernamePasswordAuthenticationToken(account, null, List.of()));
    }
}
