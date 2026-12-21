package com.daebangg.sayroam.common.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.validation.InputText;

import java.util.Locale;

public record EmailAddress(String value) {
    public static final int MAX_LENGTH = 254;
    public static final int COLUMN_LENGTH = 255;
    private static final String ATOM = "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+";
    private static final String LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
    public static final String PATTERN = "^(?=.{1,254}$)(?=[^@]{1,64}@)" + ATOM + "(?:\\." + ATOM + ")*@"
            + LABEL + "(?:\\." + LABEL + ")+$";

    public EmailAddress {
        value = InputText.trim(value);
        if (value == null || value.length() > MAX_LENGTH || !value.matches(PATTERN)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        value = value.toLowerCase(Locale.ROOT);
    }

    public static boolean isValid(String value) {
        String trimmed = InputText.trim(value);
        return trimmed != null && trimmed.length() <= MAX_LENGTH && trimmed.matches(PATTERN);
    }

    @Override
    public String toString() {
        return "EmailAddress[redacted]";
    }
}
