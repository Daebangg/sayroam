package com.daebangg.sayroam.recruitment.domain.error;

import com.daebangg.sayroam.global.exception.ErrorCode;
import com.daebangg.sayroam.global.exception.ErrorType;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RecruitmentErrorCode implements ErrorCode {
    RECRUITMENT_NOT_FOUND(ErrorType.NOT_FOUND, "Recruitment does not exist"),
    RECRUITMENT_CHAT_NOT_FOUND(ErrorType.NOT_FOUND, "Recruitment chat does not exist"),
    RECRUITMENT_CHAT_AGE_MISMATCH(ErrorType.FORBIDDEN, "Age does not match the recruitment conditions"),
    RECRUITMENT_CHAT_GENDER_MISMATCH(ErrorType.FORBIDDEN, "Gender does not match the recruitment conditions"),
    RECRUITMENT_APPLICATION_NOT_FOUND(ErrorType.NOT_FOUND, "Recruitment application does not exist"),
    RECRUITMENT_APPLICATION_PENDING(ErrorType.CONFLICT, "An application is already pending"),
    RECRUITMENT_APPLICATION_NOT_PENDING(ErrorType.CONFLICT, "The application is no longer pending"),
    RECRUITMENT_DESTINATION_UNAVAILABLE(ErrorType.INVALID, "Destination is unavailable"),
    RECRUITMENT_MEMBER_UNAVAILABLE(ErrorType.CONFLICT, "A member is no longer available"),
    RECRUITMENT_CONFIRMED(ErrorType.CONFLICT, "The trip is already confirmed"),
    RECRUITMENT_EXPIRED(ErrorType.CONFLICT, "The travel period has ended"),
    RECRUITMENT_FULL(ErrorType.CONFLICT, "Recruitment capacity has been reached"),
    RECRUITMENT_PLAN_LOCKED(ErrorType.CONFLICT, "Members have already joined this trip"),
    RECRUITMENT_MEMBER_REQUIRED(ErrorType.CONFLICT, "At least one member besides the host must join"),
    RECRUITMENT_MEMBER_NOT_FOUND(ErrorType.NOT_FOUND, "Recruitment member does not exist"),
    RECRUITMENT_ALREADY_JOINED(ErrorType.CONFLICT, "The user has already joined"),
    RECRUITMENT_MEMBER_REMOVED(ErrorType.FORBIDDEN, "Removed members cannot rejoin");

    private final ErrorType type;
    private final String message;

    @Override
    public String getCode() {
        return name();
    }
}
