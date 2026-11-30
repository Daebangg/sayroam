package com.daebangg.sayroam.auth.application.dto;

import com.daebangg.sayroam.auth.domain.AccountVerificationPurpose;
import com.daebangg.sayroam.global.mail.EmailLanguage;

public record RequestAccountVerificationCommand(long userId, long expectedAuthVersion, AccountVerificationPurpose purpose,
                                                 String remoteAddress, EmailLanguage language) {
}
