package com.daebangg.sayroam.user.domain.error;

import com.daebangg.sayroam.global.exception.ErrorCode;
import com.daebangg.sayroam.global.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {

    USER_ACCOUNT_NOT_FOUND(ErrorType.NOT_FOUND, "USER_ACCOUNT_NOT_FOUND", "Account was not found"),
    USER_ACCOUNT_CHANGE_CONFLICT(ErrorType.CONFLICT, "USER_ACCOUNT_CHANGE_CONFLICT", "Account changed; verify again"),
    USER_EMAIL_ALREADY_REGISTERED(ErrorType.CONFLICT, "USER_EMAIL_ALREADY_REGISTERED", "Email is already registered"),
    USER_SOCIAL_ACCOUNT_CONFLICT(ErrorType.CONFLICT, "USER_SOCIAL_ACCOUNT_CONFLICT", "Social account is already linked"),
    USER_SOCIAL_ACCOUNT_INVALID(ErrorType.INVALID, "USER_SOCIAL_ACCOUNT_INVALID", "Social account is invalid"),
    USER_PASSWORD_CHANGE_NOT_ALLOWED(ErrorType.INVALID, "USER_PASSWORD_CHANGE_NOT_ALLOWED", "Password is not registered"),
    USER_PASSWORD_HASH_INVALID(ErrorType.INVALID, "USER_PASSWORD_HASH_INVALID", "Password hash is invalid"),

    USER_NICKNAME_REQUIRED(
            ErrorType.INVALID,
            "USER_NICKNAME_REQUIRED",
            "Nickname is required"
    ),
    USER_NICKNAME_TOO_LONG(
            ErrorType.INVALID,
            "USER_NICKNAME_TOO_LONG",
            "Nickname must be 50 characters or less"
    ),
    USER_NICKNAME_INVALID(
            ErrorType.INVALID,
            "USER_NICKNAME_INVALID",
            "Nickname must not contain control characters"
    ),
    USER_PROFILE_IMAGE_URL_TOO_LONG(
            ErrorType.INVALID,
            "USER_PROFILE_IMAGE_URL_TOO_LONG",
            "Profile image URL must be 500 characters or less"
    ),
    USER_PROFILE_IMAGE_URL_INVALID(
            ErrorType.INVALID,
            "USER_PROFILE_IMAGE_URL_INVALID",
            "Profile image URL must be an HTTP(S) URL or a supported avatar path"
    ),
    USER_PROFILE_IMAGE_INVALID(
            ErrorType.INVALID,
            "USER_PROFILE_IMAGE_INVALID",
            "Profile image must be a valid JPEG or PNG up to 2MB and 4096 pixels per side"
    ),
    USER_BIRTH_DATE_INVALID(
            ErrorType.INVALID,
            "USER_BIRTH_DATE_INVALID",
            "Birthday must be a valid date and not in the future"
    ),
    USER_BIRTH_YEAR_INVALID(
            ErrorType.INVALID,
            "USER_BIRTH_YEAR_INVALID",
            "Birth year must be positive and not in the future"
    );

    private final ErrorType type;
    private final String code;
    private final String message;
}
