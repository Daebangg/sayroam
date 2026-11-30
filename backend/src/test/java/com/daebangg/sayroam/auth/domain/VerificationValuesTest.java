package com.daebangg.sayroam.auth.domain;

import com.daebangg.sayroam.auth.domain.error.AuthException;
import org.junit.jupiter.api.Test;

import java.security.SecureRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VerificationValuesTest {
    @Test
    void 증명과_OAuth_비밀값은_정해진_길이만_허용하며_로그에_노출하지_않는다() {
        String value = VerificationProof.create(new SecureRandom()).value();
        assertThat(value).hasSize(VerificationProof.LENGTH);
        assertThat(VerificationProof.parse(value)).isPresent();
        assertThat(VerificationProof.parse("a".repeat(100_000))).isEmpty();
        assertThat(VerificationProof.parse(value + "x")).isEmpty();
        assertThat(VerificationProof.parse("/".repeat(VerificationProof.LENGTH))).isEmpty();
        assertThat(new VerificationProof(value).toString()).doesNotContain(value);
        OAuthSecret secret = OAuthSecret.create();
        assertThat(secret.value()).hasSize(OAuthSecret.LENGTH);
        assertThat(secret.challenge()).hasSize(OAuthSecret.LENGTH);
        assertThat(secret.toString()).doesNotContain(secret.value());
        assertThatThrownBy(() -> new OAuthSecret("a".repeat(100_000))).isInstanceOf(AuthException.class);
    }

    @Test
    void 인증_코드와_OAuth_인가_코드는_유효한_범위만_허용한다() {
        assertThat(VerificationCode.create(new SecureRandom()).value()).matches(VerificationCode.PATTERN);
        assertThat(new VerificationCode("000001").value()).isEqualTo("000001");
        assertThatThrownBy(() -> new VerificationCode("0000000")).isInstanceOf(AuthException.class);
        assertThatThrownBy(() -> new VerificationCode("12345a")).isInstanceOf(AuthException.class);
        assertThat(new OAuthAuthorizationCode("a".repeat(OAuthAuthorizationCode.MAX_LENGTH)).value()).hasSize(4096);
        assertThatThrownBy(() -> new OAuthAuthorizationCode("a".repeat(OAuthAuthorizationCode.MAX_LENGTH + 1)))
                .isInstanceOf(AuthException.class);
    }
}
