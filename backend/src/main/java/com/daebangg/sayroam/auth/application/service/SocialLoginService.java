package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.SocialAccountResult;
import com.daebangg.sayroam.auth.application.dto.SocialAuthorizationResult;
import com.daebangg.sayroam.auth.application.dto.SocialCallbackCommand;
import com.daebangg.sayroam.auth.application.dto.SocialExchangeResult;
import com.daebangg.sayroam.auth.application.dto.SocialIdentity;
import com.daebangg.sayroam.auth.application.dto.TokenPairResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.SocialAuthStore;
import com.daebangg.sayroam.auth.application.port.out.SocialIdentityProvider;
import com.daebangg.sayroam.auth.domain.OAuthAuthorizationCode;
import com.daebangg.sayroam.auth.domain.OAuthSecret;
import com.daebangg.sayroam.auth.domain.SocialAuthSettings;
import com.daebangg.sayroam.auth.domain.VerificationDigests;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import com.daebangg.sayroam.common.domain.EmailAddress;
import com.daebangg.sayroam.user.domain.Nickname;
import com.daebangg.sayroam.user.domain.SocialProvider;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class SocialLoginService {
    private final SocialIdentityProvider socialIdentityProvider;
    private final SocialAuthStore socialAuthStore;
    private final AuthQueryRepository authQueryRepository;
    private final AccountWriteService accountWriteService;
    private final LoginTokenService loginTokenService;
    private final SocialAuthSettings socialAuthSettings;

    public SocialLoginService(SocialIdentityProvider socialIdentityProvider, SocialAuthStore state, AuthQueryRepository authQueryRepository,
                              AccountWriteService accountWriteService, LoginTokenService loginTokenService, SocialAuthSettings socialAuthSettings) {
        this.socialIdentityProvider = socialIdentityProvider;
        this.socialAuthStore = state;
        this.authQueryRepository = authQueryRepository;
        this.accountWriteService = accountWriteService;
        this.loginTokenService = loginTokenService;
        this.socialAuthSettings = socialAuthSettings;
    }

    public List<SocialProvider> availableProviders() {
        return socialIdentityProvider.availableProviders();
    }

    public SocialProvider parseProvider(String value) {
        try {
            return SocialProvider.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new AuthException(AuthErrorCode.SOCIAL_PROVIDER_DISABLED);
        }
    }

    public SocialAuthorizationResult start(SocialProvider provider, String returnPath, String browserBinding, boolean requestEmailConsent) {
        socialAuthSettings.requireReturnPath(returnPath);
        requireSecret(browserBinding);
        String state = OAuthSecret.create().value();
        String verifier = OAuthSecret.create().value();
        SocialAuthStore.Transaction transaction = new SocialAuthStore.Transaction(provider, SocialAuthStore.Purpose.LOGIN,
                digest(browserBinding), returnPath, verifier, null);
        URI uri = socialIdentityProvider.authorizationUri(provider, new SocialIdentityProvider.AuthorizationRequest(state,
                new OAuthSecret(verifier).challenge(), requestEmailConsent));
        if (!socialAuthStore.saveTransaction(digest(state), transaction, socialAuthSettings.transactionTtl())) {
            throw new AuthException(AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE);
        }
        return new SocialAuthorizationResult(uri, socialAuthSettings.transactionTtl().toSeconds());
    }

    public URI callback(SocialCallbackCommand command) {
        SocialProvider provider = command.provider();
        String state = command.state();
        String code = command.code();
        String error = command.error();
        String browserBinding = command.browserBinding();
        requireSecret(state);
        requireSecret(browserBinding);
        SocialAuthStore.Transaction transaction = socialAuthStore.consumeTransaction(digest(state), provider, digest(browserBinding))
                .orElseThrow(() -> new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID));
        if (transaction.purpose() != SocialAuthStore.Purpose.LOGIN) {
            throw new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID);
        }
        SocialAuthStore.Result result;
        try {
            if (error != null) {
                throw new AuthException("access_denied".equals(error) && code == null
                        ? AuthErrorCode.SOCIAL_AUTH_CANCELLED : AuthErrorCode.SOCIAL_AUTH_FAILED);
            }
            OAuthAuthorizationCode authorizationCode = new OAuthAuthorizationCode(code);
            SocialIdentity identity = socialIdentityProvider.authenticate(provider, new SocialIdentityProvider.Callback(authorizationCode.value(), state,
                    transaction.codeVerifier()));
            if (identity.provider() != provider) {
                throw new AuthException(AuthErrorCode.SOCIAL_AUTH_FAILED);
            }
            Optional<SocialAccountResult> account = authQueryRepository.findActiveSocialAccount(provider, identity.providerUserId());
            if (account.isPresent()) {
                result = new SocialAuthStore.Result(SocialAuthStore.Status.LOGIN_READY, identity, account.orElseThrow(), null);
            } else {
                String email = verifiedEmail(identity);
                Optional<SocialAccountResult> existing = authQueryRepository.findActiveSocialAccountByEmail(email);
                if (existing.isPresent()) {
                    result = new SocialAuthStore.Result(SocialAuthStore.Status.AUTO_LINK_READY, identity, existing.orElseThrow(), null);
                } else if (socialEmailExists(email)) {
                    throw new AuthException(AuthErrorCode.EMAIL_ALREADY_REGISTERED);
                } else {
                    result = new SocialAuthStore.Result(SocialAuthStore.Status.SIGNUP_REQUIRED, identity, null, null);
                }
            }
        } catch (AuthException exception) {
            result = new SocialAuthStore.Result(SocialAuthStore.Status.FAILED, null, null, exception.getErrorCode());
        }
        String resultCode = OAuthSecret.create().value();
        if (!socialAuthStore.saveResult(digest(resultCode), digest(browserBinding), result, socialAuthSettings.resultTtl())) {
            throw new AuthException(AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE);
        }
        // URL에는 로그인 토큰·회원 정보·공급자 오류를 넣지 않는다. fragment는 HTTP Referer로 전송되지 않는다.
        URI location = URI.create(transaction.returnPath() + "#social_result=" + resultCode);
        return socialAuthSettings.frontendOrigin() == null ? location : socialAuthSettings.frontendOrigin().resolve(location);
    }

    private boolean socialEmailExists(String email) {
        try {
            return authQueryRepository.emailExists(email);
        } catch (AuthException exception) {
            // 공통 이메일 조회가 실패해도 소셜 콜백은 기존 소셜 오류 코드로 결과를 저장한다.
            if (exception.getErrorCode() == AuthErrorCode.AUTHENTICATION_UNAVAILABLE) {
                throw new AuthException(AuthErrorCode.SOCIAL_AUTH_UNAVAILABLE, exception);
            }
            throw exception;
        }
    }

    public SocialExchangeResult exchange(String resultCode, String browserBinding) {
        requireSecret(resultCode);
        requireSecret(browserBinding);
        SocialAuthStore.Result result = socialAuthStore.consumeResult(digest(resultCode), digest(browserBinding))
                .orElseThrow(() -> new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID));
        return switch (result.status()) {
            case FAILED -> throw new AuthException(result.error());
            case AUTO_LINK_READY -> {
                SocialAccountResult current = accountWriteService.linkVerifiedEmail(result.account(), result.identity());
                yield new SocialExchangeResult(loginTokenService.issue(current.userId(), current.authVersion()), null, false);
            }
            case LOGIN_READY -> {
                // 콜백 이후 탈퇴·연결 해제·인증 버전 변경도 다시 검사한다.
                SocialAccountResult current = authQueryRepository.findActiveSocialAccount(result.identity().provider(), result.identity().providerUserId())
                        .filter(account -> account.equals(result.account()))
                        .orElseThrow(() -> new AuthException(AuthErrorCode.AUTHENTICATION_REVOKED));
                yield new SocialExchangeResult(loginTokenService.issue(current.userId(), current.authVersion()), null, false);
            }
            case SIGNUP_REQUIRED -> {
                // 신규 회원도 공급자 이름으로 가입한 뒤 같은 응답에서 로그인한다.
                yield completeSignup(result.identity());
            }
        };
    }

    public TokenPairResult signup(String ticket, String browserBinding) {
        requireSecret(ticket);
        requireSecret(browserBinding);
        SocialIdentity identity = socialAuthStore.consumeSignup(digest(ticket), digest(browserBinding))
                .orElseThrow(() -> new AuthException(AuthErrorCode.SOCIAL_AUTH_INVALID));
        return completeSignup(identity).tokens();
    }

    private SocialExchangeResult completeSignup(SocialIdentity identity) {
        String email = verifiedEmail(identity);
        Optional<SocialAccountResult> existing = authQueryRepository.findActiveSocialAccountByEmail(email);
        SocialAccountResult account = existing.isPresent() ? accountWriteService.linkVerifiedEmail(existing.orElseThrow(), identity)
                : accountWriteService.registerSocial(identity, email, Nickname.fromDisplayName(identity.displayName()).value(), Instant.now());
        // 토큰 발급 전에 가입이나 연결을 커밋한다.
        return new SocialExchangeResult(loginTokenService.issue(account.userId(), account.authVersion()), null, existing.isEmpty());
    }

    private static String verifiedEmail(SocialIdentity identity) {
        if (!identity.emailVerified() || !EmailAddress.isValid(identity.email())) {
            throw new AuthException(AuthErrorCode.SOCIAL_EMAIL_REQUIRED);
        }
        return new EmailAddress(identity.email()).value();
    }

    private static void requireSecret(String value) {
        new OAuthSecret(value);
    }

    private static String digest(String value) { return VerificationDigests.sha256(value); }

}
