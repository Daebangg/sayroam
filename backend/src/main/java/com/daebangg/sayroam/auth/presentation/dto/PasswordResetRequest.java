package com.daebangg.sayroam.auth.presentation.dto;

import com.daebangg.sayroam.auth.domain.Password;
import com.daebangg.sayroam.auth.domain.VerificationProof;
import com.daebangg.sayroam.common.domain.EmailAddress;
import com.daebangg.sayroam.global.validation.InputText;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PasswordResetRequest(
        @Schema(description = "코드를 확인한 이메일", example = "user@example.com")
        @NotBlank @Email @Size(max = EmailAddress.MAX_LENGTH) @Pattern(regexp = EmailAddress.PATTERN) String email,
        @Schema(description = "비밀번호 재설정 코드 확인에서 발급한 전용 일회성 증명", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Pattern(regexp = VerificationProof.PATTERN) String resetProof,
        @Schema(description = "가입과 같은 8~24자, 대문자·숫자·특수문자 포함, 공백·숨김 문자 불가 정책. 공백 제거·대소문자 변환 없이 처리", accessMode = Schema.AccessMode.WRITE_ONLY)
        @NotBlank @Size(min = Password.MIN_LENGTH, max = Password.MAX_LENGTH)
        @Pattern(regexp = Password.PATTERN) String newPassword) {
    public PasswordResetRequest { email = InputText.trim(email); }
    @Override public String toString() { return "PasswordResetRequest[redacted]"; }
}
