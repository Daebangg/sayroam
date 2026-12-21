package com.daebangg.sayroam.user.application.port.out;

import com.daebangg.sayroam.user.application.dto.UserLoginMethodsResult;

public interface UserQueryRepository {
    UserLoginMethodsResult findLoginMethods(long userId);
}
