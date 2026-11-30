package com.daebangg.sayroam.user.infrastructure.persistence;

import com.daebangg.sayroam.support.DatabaseIntegrationTest;
import com.daebangg.sayroam.user.application.dto.UserLoginMethodsResult;
import com.daebangg.sayroam.user.application.port.out.UserQueryRepository;
import com.daebangg.sayroam.user.domain.SocialProvider;
import com.daebangg.sayroam.user.domain.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class UserQueryRepositoryTest extends DatabaseIntegrationTest {
    @Autowired UserQueryRepository userQueryRepository;
    @Autowired EntityManager entityManager;

    @Test
    void 비밀번호와_여러_소셜_로그인_수단을_중복_없이_조합한다() {
        User user = User.verifiedEmailMember("query@example.com", "회원", LocalDateTime.of(2026, 11, 30, 10, 0), "hash");
        user.linkSocialAccount(SocialProvider.NAVER, "naver-subject", "query@example.com");
        user.linkSocialAccount(SocialProvider.GOOGLE, "google-subject", "query@example.com");
        entityManager.persist(user);
        entityManager.flush();
        long userId = user.getId();
        entityManager.clear();

        UserLoginMethodsResult result = userQueryRepository.findLoginMethods(userId);

        assertThat(result.passwordEnabled()).isTrue();
        assertThat(result.socialProviders()).containsExactly(SocialProvider.GOOGLE, SocialProvider.NAVER);
    }

    @Test
    void 비밀번호와_소셜_연결이_없는_회원도_조회한다() {
        User user = User.verifiedEmailMember("empty-query@example.com", "회원", LocalDateTime.of(2026, 11, 30, 10, 0));
        entityManager.persist(user);
        entityManager.flush();
        entityManager.clear();

        UserLoginMethodsResult result = userQueryRepository.findLoginMethods(user.getId());

        assertThat(result.passwordEnabled()).isFalse();
        assertThat(result.socialProviders()).isEmpty();
    }
}
