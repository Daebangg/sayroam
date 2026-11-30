package com.daebangg.sayroam.auth.application.service;

import com.daebangg.sayroam.auth.application.dto.AccountCredentialsResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountResult;
import com.daebangg.sayroam.auth.application.dto.VerifiedAccountActionResult;
import com.daebangg.sayroam.auth.application.port.out.AuthQueryRepository;
import com.daebangg.sayroam.auth.application.port.out.PasswordHasher;
import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;
import com.daebangg.sayroam.auth.domain.error.AuthErrorCode;
import com.daebangg.sayroam.auth.domain.error.AuthException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PasswordChangeServiceTests {
    private final AuthQueryRepository accounts = mock(AuthQueryRepository.class);
    private final PasswordHasher passwords = mock(PasswordHasher.class);
    private final AccountVerificationService verification = mock(AccountVerificationService.class);
    private final AccountWriteService changes = mock(AccountWriteService.class);
    private final PasswordChangeService service = new PasswordChangeService(accounts, passwords, verification, changes);

    @ParameterizedTest
    @MethodSource("invalidPasswords")
    void rejectsInvalidPasswordBeforeLookupProofConsumptionOrMutation(String password) {
        assertThatThrownBy(() -> service.change(55, 3, "unused-proof", password))
                .isInstanceOfSatisfying(AuthException.class,
                        exception -> assertThat(exception.getErrorCode()).isEqualTo(AuthErrorCode.PASSWORD_POLICY_VIOLATION));
        verifyNoInteractions(accounts, passwords, verification, changes);
    }

    @Test
    void preservesPasswordAndUsesTheVerifiedAccountBinding() {
        String email = "member@example.test";
        String password = "NewPass1!";
        String proof = "p".repeat(43);
        when(accounts.findActiveVerifiedAccount(55)).thenReturn(Optional.of(new VerifiedAccountResult(email, 3)));
        when(accounts.findActiveCredentials(email)).thenReturn(Optional.of(new AccountCredentialsResult(55, "old-hash", 3)));
        when(passwords.hash(password)).thenReturn("new-hash");
        when(verification.consumeProof(55, 3, AccountVerificationPurpose.PASSWORD_CHANGE, proof))
                .thenReturn(new VerifiedAccountActionResult(email, 3, Instant.parse("2026-01-01T00:00:00Z")));

        service.change(55, 3, proof, password);

        verify(passwords).hash(password);
        verify(changes).change(55, email, 3, "new-hash");
    }

    static Stream<String> invalidPasswords() {
        return Stream.of(null, "", "short", "        ", "x".repeat(129));
    }
}
