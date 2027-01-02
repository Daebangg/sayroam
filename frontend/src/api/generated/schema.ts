/** OpenAPI에서 자동 생성합니다. 직접 수정하지 말고 pnpm api:generate를 실행하세요. */
export interface paths {
    "/api/auth/account-deletion": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 본인 회원 탈퇴·계정 프로필 및 로그인 수단 정리
         * @description Bearer 인증과 CSRF 쿠키·X-XSRF-TOKEN 헤더 필요. ACCOUNT_DELETION 이메일 본인 확인의 accountProof만 한 번 소비합니다. 현재 회원의 탈퇴 상태·프로필 익명화·인증 버전 증가와 비밀번호·소셜 로그인 연결·개인 여행 성향·수신 알림 삭제를 한 DB 트랜잭션으로 커밋합니다. 회원 ID와 채팅·정산 등 공유 기록의 참조는 보존합니다. 모든 기기의 기존 로그인·Access 인증·Refresh 갱신을 차단하고 현재 Refresh 쿠키를 만료시킵니다. 같은 이메일로 재가입하면 새 회원이며 기존 계정을 복원하지 않습니다. 응답 유실·DB 커밋 결과 불확실 시 자동 재전송·자동 재가입하지 마세요.
         */
        post: operations["delete"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/account-verifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 계정 관리용 이메일 본인 확인 코드 발급·재발송
         * @description Bearer 인증과 CSRF 쿠키·X-XSRF-TOKEN 헤더가 모두 필요합니다. DB의 현재 인증된 대표 이메일로만 발송합니다. PASSWORD_CHANGE/ACCOUNT_DELETION의 코드·증명은 분리하고 발송 제한은 합산합니다. 승인된 재발급은 같은 목적의 이전 코드·증명을 무효화합니다. 이 API는 비밀번호 변경·탈퇴를 실행하지 않습니다.
         */
        post: operations["request_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/account-verifications/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 계정 관리용 코드 검증·일회성 증명 발급
         * @description 같은 회원·현재 이메일·목적·인증 버전·요청 ID·코드를 확인한 후 코드를 소비하고 accountProof를 한 번 반환합니다. 증명은 해당 목적의 작업에서 한 번만 소비할 수 있습니다. 가입용 signupProof와 호환되지 않습니다. 확인 응답을 잃으면 코드를 재사용하지 말고 새로 발급해야 합니다. PASSWORD_CHANGE 증명은 PATCH /api/auth/password, ACCOUNT_DELETION 증명은 POST /api/auth/account-deletion에서 사용합니다.
         */
        post: operations["confirm_1"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/csrf": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * CSRF 쿠키 최초 발급
         * @description 응답의 XSRF-TOKEN 쿠키 값을 로그인·가입·토큰 갱신·로그아웃 등 이후 변경 요청의 X-XSRF-TOKEN 헤더에 전달합니다. 토큰은 응답 본문에 넣지 않습니다. 로그인·갱신·로그아웃은 현재 CSRF 쿠키를 유지하며 쿠키가 없거나 만료됐으면 다시 준비합니다.
         */
        get: operations["csrf"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/email-verifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이메일 인증 코드 발급·재발송
         * @description CSRF 쿠키와 X-XSRF-TOKEN 헤더 필요. 코드는 6자리이며 응답에 포함하지 않습니다. 발송 전 DB 가입 여부를 확인하며 이미 가입된 이메일은 메일을 보내지 않고 409 EMAIL_ALREADY_REGISTERED를 반환합니다. 재발급 승인 시 이전 코드와 가입용 증명은 무효화합니다.
         */
        post: operations["request"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/email-verifications/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이메일 인증 코드 검증 및 가입용 증명 발급
         * @description 이메일·요청 ID·코드를 원자적으로 확인하고 코드를 소비합니다. 성공한 코드는 다시 사용할 수 없습니다. SMTP 설정 없이 기존 코드 검증은 가능하지만 Redis는 필요합니다. 가입용 증명은 POST /api/auth/signup에서 한 번 사용할 수 있습니다.
         */
        post: operations["confirm"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/login": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이메일·비밀번호 로그인
         * @description XSRF-TOKEN 쿠키와 X-XSRF-TOKEN 헤더 필요. 활성·이메일 인증 회원의 비밀번호를 확인해 Access Token을 본문에, Refresh Token을 HttpOnly 쿠키에 발급합니다. Redis 저장이 완료된 뒤 응답합니다. 이메일 없음·비밀번호 불일치·탈퇴·비밀번호 미등록은 같은 실패 응답입니다. 첫 실패부터 300초 동안 정규화한 이메일은 5회, 서버가 확인한 IP는 여러 이메일에 걸쳐 100회 실패하면 각각 300초 차단합니다. 이메일 다섯 번째 실패 또는 IP 백 번째 실패부터 429이며 차단 중 요청으로 연장하지 않습니다. 401의 remainingAttempts는 해당 이메일 기준이며 로그인 성공 시 이메일 실패 횟수만 초기화합니다. rememberMe=false는 세션 쿠키, 생략·true는 영속 쿠키이며 갱신에도 유지합니다. Authorization 헤더 없이 호출하세요.
         */
        post: operations["login"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/logout": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 현재 로그인 로그아웃
         * @description XSRF-TOKEN 쿠키·X-XSRF-TOKEN 헤더가 필요합니다. sayroam_refresh 쿠키에 연결된 로그인만 갱신 불가로 만들고 쿠키를 만료시킵니다. Access Token은 필요하지 않으며 Authorization 헤더는 무시합니다. 쿠키 없음·형식 오류·만료·이미 폐기된 토큰도 204로 정리합니다. 같은 이름의 중복 쿠키는 401로 거절합니다. 이미 발급한 Access Token은 만료(기본 15분, 최대 30초 시간 오차)까지 유효하므로 클라이언트 메모리에서도 제거해야 합니다. 모든 기기 로그아웃·계정 삭제·비밀번호 변경은 포함하지 않습니다.
         */
        post: operations["logout"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/password": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 본인 비밀번호 변경·모든 기존 로그인 무효화
         * @description Bearer 인증과 CSRF 쿠키·X-XSRF-TOKEN 헤더 필요. PASSWORD_CHANGE 이메일 본인 확인의 accountProof를 한 번 소비합니다. 기존 비밀번호가 등록된 본인 계정만 변경하며 소셜 전용 계정에 비밀번호를 새로 등록하지 않습니다. 해시·변경 시각·인증 버전 증가를 같은 DB 트랜잭션으로 커밋합니다. 모든 기기의 기존 Access/Refresh는 이후 인증·갱신에서 거절됩니다. 성공 시 현재 Refresh 쿠키를 만료시키며 프론트는 Access Token·회원 정보·진행 중 갱신을 정리하고 새 비밀번호로 재로그인해야 합니다. 응답 유실 시 자동 재전송하지 마세요.
         */
        patch: operations["change"];
        trace?: never;
    };
    "/api/auth/password-reset": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 비밀번호 재설정·모든 기존 로그인 무효화
         * @description 로그인 없이 CSRF 쿠키·헤더와 email·resetProof·newPassword를 전달합니다. 활성·이메일 인증·기존 비밀번호 로그인 계정에만 적용하며 소셜 전용 계정에 비밀번호를 추가하지 않습니다. 증명을 일회성 소비한 뒤 비밀번호 해시·변경 시각·authVersion을 같은 DB 트랜잭션에서 갱신합니다. 성공 시 자동 로그인하지 않으며 모든 기기의 기존 Access/Refresh를 차단합니다. 현재 브라우저의 로그인 상태·회원 정보·진행 중 갱신을 정리하고 새 비밀번호로 재로그인하세요. 응답 유실·503 시 자동 재전송하지 말고 재로그인으로 결과를 확인한 뒤 필요하면 새 코드를 요청하세요.
         */
        post: operations["resetPassword"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/password-reset-verifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 비밀번호 찾기 코드 발송·재발송
         * @description 로그인 없이 CSRF 쿠키·X-XSRF-TOKEN 헤더로 요청합니다. Bearer 헤더 없이 호출하세요. 가입·비밀번호 등록 여부와 무관하게 동일한 안내 메일·6자리 코드와 응답을 제공합니다. 코드 확인은 이메일 소유 확인이며 비밀번호 재설정 가능 여부를 보장하지 않습니다. 이메일/IP 발송 제한과 재발송 대기는 계정 여부와 무관하게 적용합니다. 재발급 승인 시 기존 코드·재설정 증명을 무효화합니다.
         */
        post: operations["requestPasswordReset"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/password-reset-verifications/verify": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 비밀번호 찾기 코드 확인·재설정 증명 발급
         * @description 로그인 없이 CSRF 쿠키·헤더로 이메일·verificationId·6자리 코드를 전달합니다. 성공한 코드는 일회성 소비합니다. resetProof는 재설정 전용이며 가입·로그인 중 변경·탈퇴 증명과 호환되지 않습니다. 발송 이후 계정이나 인증 버전이 바뀌면 새 코드가 필요합니다. 증명은 자동 저장하거나 요청을 자동 반복하지 마세요.
         */
        post: operations["confirmPasswordReset"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/refresh": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 토큰 갱신
         * @description 브라우저의 sayroam_refresh HttpOnly 쿠키와 XSRF-TOKEN 쿠키·X-XSRF-TOKEN 헤더가 필요합니다. Access Token 없이 호출하며 이 경로에서는 Authorization 헤더를 인증에 사용하지 않습니다. 활성 회원을 확인한 뒤 Refresh Token을 일회성 교체합니다. 이전 값 재사용·동시 갱신은 해당 로그인의 갱신 권한을 폐기합니다. 클라이언트는 갱신 요청을 직렬화하고 불확실한 응답을 자동 재시도하지 않아야 합니다. 절대 만료는 연장하지 않으며 로그인 시 rememberMe의 세션/영속 쿠키 선택을 유지합니다.
         */
        post: operations["refresh"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/signup": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이메일 인증 후 회원가입
         * @description CSRF 쿠키와 X-XSRF-TOKEN 헤더 필요. 가입용 증명을 먼저 일회성 소비한 뒤 일반 회원과 비밀번호 해시를 함께 저장합니다. DB 실패 시 증명을 복구하지 않으며 새 이메일 인증이 필요합니다. 자동 로그인과 JWT 발급은 수행하지 않습니다.
         */
        post: operations["signup"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/social/{provider}/authorizations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 소셜 로그인 인증 시작
         * @description 활성화한 Google·Kakao·Naver만 사용합니다. Google·Kakao는 계정 선택을 요청하고 Naver는 재로그인 화면을 요청합니다. Naver 이메일 재동의 요청은 reprompt를 사용합니다. CSRF 쿠키·헤더 필요. HttpOnly 브라우저 바인딩 쿠키를 설정하고 state 및 지원 공급자의 PKCE S256 인증 주소를 반환합니다. 같은 브라우저에서 authorizationUrl로 이동하세요. returnPath는 서버 허용 목록만 사용합니다. Bearer 헤더 없이 호출하세요.
         */
        post: operations["startSocialLogin"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/social/{provider}/callback": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 공급자 인증 콜백
         * @description 공급자가 GET 리다이렉트로 호출합니다. state·공급자·브라우저 바인딩을 검사해 일회성 소비합니다. 검증한 콜백만 허용된 returnPath#social_result=<일회성 코드>로 302 이동합니다. 바인딩 오류는 리다이렉트하지 않고 ProblemDetail을 반환합니다. 기존 Refresh 쿠키·Bearer 헤더·세션에 의존하지 않습니다.
         */
        get: operations["socialLoginCallback"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/social/providers": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 사용 가능한 소셜 로그인 공급자
         * @description 인증 없이 현재 서버에서 활성화한 공급자 목록만 반환합니다. 자격 정보는 공개하지 않습니다.
         */
        get: operations["listSocialProviders"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/social/results/exchange": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 소셜 로그인 결과 일회성 교환
         * @description 인증을 시작한 브라우저의 HttpOnly 바인딩 쿠키와 CSRF 쿠키·헤더 필요. social_result 값을 읽은 뒤 주소에서 제거하세요. 소셜이 검증한 이메일이 기존 활성·이메일 인증 회원과 일치하면 결과 소비 시 같은 회원에 소셜을 연결하고 추가 로그인 없이 AUTHENTICATED를 반환합니다. AUTHENTICATED이면 login 본문과 Refresh 쿠키, 신규 회원도 공급자 이름·별명으로 가입하고 같은 응답에서 AUTHENTICATED를 반환합니다. 이름이 없으면 기본 닉네임을 사용하며 닉네임 입력 화면은 없습니다. 이메일이 없거나 사용할 수 없으면 SOCIAL_EMAIL_REQUIRED로 제공 동의를 안내하며 인증 메일은 보내지 않습니다. 실패 결과는 해당 ProblemDetail로 반환합니다. 소비 후 응답 유실·장애 시 자동 재시도하지 말고 소셜 인증을 다시 시작하세요.
         */
        post: operations["exchangeSocialLoginResult"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/auth/social/signup": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 이전 소셜 가입 티켓 완료·로그인
         * @description 동일 브라우저 바인딩과 CSRF 쿠키·헤더 필요. 이전 버전에서 발급한 가입 티켓만 전달합니다. 닉네임은 공급자 이름·별명으로 정합니다. 이메일은 공급자 UserInfo에서 사용하며 인증 메일·이메일 코드·signupProof는 요구하지 않습니다. 비밀번호 자격 정보 없이 User+소셜 계정을 한 DB 트랜잭션에서 생성합니다. 같은 이메일의 기존 활성 회원은 그 계정에 연결하고 로그인합니다. 티켓 소비 또는 DB 커밋 이후 실패 시 복원·자동 재시도하지 않습니다.
         */
        post: operations["completeSocialSignup"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-candidates": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 동행 등록 전 후보 조회
         * @description 여행지와 기간, 선택한 상대 조건으로 동행 후보를 미리 조회합니다. 한국 시간 기준 겹치는 기간이 지난 후보는 제외합니다. 상대의 희망 조건은 로그인 회원의 프로필과 비교합니다. 만 나이와 성별은 해당 등록에서 공개한 값만 반환합니다. 전달한 4문항 점수를 상대 모집의 저장값과 비교합니다. 점수를 모두 생략하면 프로필을 초기값으로 사용합니다. STYLE 정렬은 저장값이 완성된 후보를 대상으로 합니다.
         */
        get: operations["previewCompanionCandidates"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-requests/{requestId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 당사자의 동행 요청 상세 */
        get: operations["getCompanionRequest"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 받은 요청 수락 또는 거절
         * @description 수락 시 양쪽 모집을 동행 확정으로 종료하고 두 사람이 참여하는 채팅방을 생성합니다. 나머지 대기 요청은 만료됩니다. 이미 만료된 요청에는 EXPIRED를 반환하며, 같은 응답을 반복해도 같은 결과와 채팅방을 반환합니다.
         */
        patch: operations["respondToCompanionRequest"];
        trace?: never;
    };
    "/api/companion-requests/{requestId}/cancel": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 확정된 동행 취소
         * @description 두 당사자 모두 한국 시간 기준 함께하는 일정의 마지막 날까지 취소할 수 있습니다. 양쪽 모집은 종료되고 자동 재개되지 않습니다. 상대방에게만 알림을 보내며 기존 채팅방은 대화 조회와 읽음 처리만 가능합니다. 재시도해도 모집 상태와 알림은 변경되지 않습니다.
         */
        post: operations["cancelCompanionMatch"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-searches": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 동행 매칭 등록
         * @description 활성 여행지와 여행 기간, 선택한 상대 조건, 제목, 소개글과 내 정보 공개 설정을 저장합니다. 회원당 활성 모집은 최대 3개입니다. 종료·확정·기간 만료된 모집은 개수에서 제외합니다. 모집에 저장할 여행 스타일 4문항 응답이 필요하며 프로필과 별도로 보관합니다.
         */
        post: operations["createCompanionSearch"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-searches/{searchId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        /**
         * 동행 매칭 조건 수정
         * @description 만료된 모집의 일정을 수정하면 CLOSED가 되어 직접 재개해야 합니다. 기존 종료 상태는 유지합니다. 종료한 기존 모집도 여행 스타일을 보완한 뒤 재개할 수 있습니다. 희망 성별과 나이 조건, 제목은 생략하면 해제합니다. 소개글과 내 정보 공개 설정, 여행 스타일은 생략하거나 null이면 유지합니다. 기존 모집에 여행 스타일 저장값이 없으면 4문항을 보내야 합니다. 동행 확정(CONFIRMED)된 모집은 수정할 수 없습니다.
         */
        put: operations["updateCompanionSearch"];
        post?: never;
        /**
         * 종료된 모집 삭제
         * @description 본인의 종료·기간 만료된 모집을 목록에서 삭제합니다. 수정과 재개는 불가능하며 신청 및 채팅 이력은 유지합니다.
         */
        delete: operations["deleteCompanionSearch"];
        options?: never;
        head?: never;
        /**
         * 동행 모집 종료 또는 재개
         * @description CLOSED는 모집 종료, ACTIVE는 모집 재개입니다. 유효한 기간에는 같은 상태를 반복 요청할 수 있습니다. 재개하려면 활성 여행지와 해당 모집에 저장된 여행 스타일 4문항 응답이 필요하며, 활성 모집이 3개 미만이어야 합니다. 한국 시간 기준 종료일이 지나면 종료·재개할 수 없으며 일정을 먼저 수정해야 합니다. 유효한 ACTIVE 등록에 같은 요청을 반복하면 한도와 무관하게 성공합니다. CONFIRMED는 수락 처리로만 전환되며 직접 지정할 수 없고, 확정된 모집은 종료·재개할 수 없습니다.
         */
        patch: operations["closeCompanionSearch"];
        trace?: never;
    };
    "/api/companion-searches/{searchId}/candidates": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 동행 매칭 후보 조회
         * @description 한국 시간 기준 오늘 이후(오늘 포함)에 두 여행 기간이 하루 이상 겹치고 양쪽의 희망 나이·성별 조건을 충족하는 후보를 조회합니다. 여행 기간의 시작일과 종료일을 포함해 겹치는 일수가 많은 순으로, 회원별 한 건을 반환합니다. 만 나이와 성별은 해당 등록에서 공개한 값만 반환합니다. STYLE 정렬과 비교는 양쪽 모집에 저장된 4문항 점수를 사용합니다. STYLE 정렬에서는 회원별로 점수가 가장 비슷한 모집 한 건을 선택합니다.
         */
        get: operations["listCompanionCandidates"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-searches/{searchId}/matching-status": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 본인 모집의 후보 탐색 상태 조회
         * @description 현재 모집 조건 버전과 상태를 조회합니다. 후보를 바로 조회할 수 있으면 NOT_REQUESTED, 종료·확정·만료·기존 자유 입력 지역이면 SKIPPED입니다.
         */
        get: operations["getCompanionMatchingStatus"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-searches/{searchId}/requests": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 모집의 보낸·받은 요청 조회
         * @description 최신 요청 순서로 반환합니다. 거절된 매칭 목록은 status=REJECTED로 조회합니다.
         */
        get: operations["listCompanionRequests"];
        put?: never;
        /** 두 모집 사이의 동행 요청 생성 또는 기존 요청 확인 */
        post: operations["sendCompanionRequest"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/companion-searches/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 본인의 동행 매칭 등록 목록
         * @description 기간 만료와 직접 종료한 등록을 포함해 최신 등록순으로 조회합니다. travelStyle은 모집 저장값이며 기존 미설정 모집은 빈 객체입니다.
         */
        get: operations["listMyCompanionSearches"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/destinations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 국내 매칭 여행지 목록·검색
         * @description 선택 가능한 국내 여행지를 이름순으로 조회합니다. 검색어가 있으면 공백을 제외하고 이름의 일부가 일치하는 여행지를 반환합니다.
         */
        get: operations["listDestinations"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/notifications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 알림 목록 조회
         * @description 로그인한 회원의 삭제되지 않은 알림을 ID 내림차순으로 조회합니다. 조회만으로 읽음 처리하지 않습니다. unreadOnly=true이면 미읽음 알림만 조회합니다. 필터 변경·재접속 시에는 beforeId를 생략하고, 다음 조회는 같은 필터와 이전 목록의 마지막 알림 ID를 전달합니다. 알림이 없으면 빈 배열을 반환합니다.
         */
        get: operations["listMyNotifications"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 내 알림 전체 읽음 처리
         * @description 처리 시점에 존재하는 본인의 미삭제·미읽음 알림을 한 번에 읽음 처리합니다. 이미 읽은 알림의 최초 읽음 시각과 삭제한 알림은 유지합니다. 알림이 없거나 반복 요청해도 204입니다. 이후 도착한 알림은 미읽음으로 남습니다. 본문의 isRead에는 true만 허용합니다.
         */
        patch: operations["readAllMyNotifications"];
        trace?: never;
    };
    "/api/notifications/{notificationId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 알림 삭제
         * @description 본인의 알림을 알림함에서 숨깁니다. 반복 삭제는 성공으로 응답하며 최초 삭제 시각을 유지합니다. 관련 여행·매칭 등 원래 데이터는 삭제하지 않습니다.
         */
        delete: operations["deleteNotification"];
        options?: never;
        head?: never;
        /**
         * 알림 읽음 상태 변경
         * @description 본인의 알림을 읽음 또는 읽지 않음으로 변경합니다. 같은 상태를 반복 요청할 수 있으며, 이미 읽은 알림에 다시 읽음을 요청해도 최초 읽음 시각을 유지합니다. 삭제한 알림은 변경할 수 없습니다.
         */
        patch: operations["updateNotificationReadStatus"];
        trace?: never;
    };
    "/api/notifications/summary": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 알림 개수 요약 조회
         * @description 로그인한 회원의 삭제되지 않은 전체 알림 개수와 미읽음 개수를 조회합니다. 목록 페이지의 개수와 무관한 전체 집계이며 알림이 없으면 두 값 모두 0입니다. 조회만으로 읽음 처리하지 않습니다.
         */
        get: operations["getMyNotificationSummary"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/places": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 장소 키워드 검색
         * @description 로그인한 회원이 여행에 담을 장소를 최대 5개 찾습니다. 지도 중심에서 찾고, 지역을 말하면 그 지역에서 찾습니다. 이름이 비슷할수록, 유명한 관광지일수록, 가까울수록 먼저 보여 줍니다.
         */
        get: operations["searchPlaces"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitment-applications/{applicationId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 참여 신청 상세 조회
         * @description 신청자와 방장만 조회할 수 있습니다.
         */
        get: operations["getRecruitmentApplication"];
        put?: never;
        post?: never;
        /**
         * 참여 신청 철회
         * @description 신청자 본인이 방장의 응답 전까지 신청을 철회합니다.
         */
        delete: operations["withdrawRecruitmentApplication"];
        options?: never;
        head?: never;
        /**
         * 참여 신청 수락·거절
         * @description 방장의 결정을 신청자에게 알립니다. 수락하면 모집 멤버로 추가하고 정원이 차면 모집을 마감합니다.
         */
        patch: operations["respondToRecruitmentApplication"];
        trace?: never;
    };
    "/api/recruitment-applications/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 내가 보낸 참여 신청 조회 */
        get: operations["listMyRecruitmentApplications"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitment-chats/{roomId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 채팅방의 모집 정보 조회
         * @description 대화 당사자에게 모집글과 문의자의 참여 신청 상태를 제공합니다.
         */
        get: operations["getRecruitmentChat"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitment-chats/{roomId}/guest": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 모집 채팅방에서 상대 내보내기
         * @description 방장이 1:1 대화에서 상대를 내보냅니다. 모집 멤버 자격은 바꾸지 않습니다.
         */
        delete: operations["removeRecruitmentChatGuest"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 전체 모집글 조회
         * @description 내 모집글 없이도 필터로 모집글을 조회합니다. 나이와 성별 조건은 열람을 제한하지 않습니다.
         */
        get: operations["listRecruitments"];
        put?: never;
        /**
         * 동행 모집글 작성
         * @description 프로필의 여행 스타일을 기본으로 사용하며 이 모집글에만 적용할 스타일을 지정할 수 있습니다.
         */
        post: operations["createRecruitment"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 모집글 상세 조회
         * @description 방장 프로필과 모집 조건, 조회자의 참여 상태와 채팅 가능 여부를 제공합니다.
         */
        get: operations["getRecruitment"];
        /**
         * 동행 모집글 수정
         * @description 여행지나 기간을 변경하면 대기 신청이 취소됩니다. 수락된 멤버가 있으면 여행지와 기간은 변경할 수 없습니다.
         */
        put: operations["updateRecruitment"];
        post?: never;
        /** 동행 모집글 삭제 */
        delete: operations["deleteRecruitment"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/applications": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 모집글별 받은 신청 조회
         * @description 해당 모집글의 방장만 조회할 수 있습니다.
         */
        get: operations["listReceivedRecruitmentApplications"];
        put?: never;
        /**
         * 채팅방에서 참여 신청
         * @description 모집글 ID와 로그인한 회원으로 기존 1:1 채팅방을 찾습니다. 해당 방에 참여 중인 문의자만 신청할 수 있습니다.
         */
        post: operations["applyForRecruitment"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/chat": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 모집글에서 1:1 대화 시작
         * @description 같은 모집글에서 대화 중이면 기존 방을 반환합니다. 새 대화는 나이·성별 조건을 확인한 뒤 열고 방장에게 알립니다.
         */
        post: operations["openRecruitmentChat"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/member-profiles": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 모집 멤버 공개 프로필 조회
         * @description 수락된 멤버에게 방장과 동행의 공개 프로필만 제공합니다.
         */
        get: operations["listRecruitmentMemberProfiles"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 모집 멤버 관리 명단 조회
         * @description 방장만 각 멤버와 연결된 채팅방 ID를 포함한 명단을 볼 수 있습니다.
         */
        get: operations["listRecruitmentMembers"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/members/{memberUserId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 모집 멤버 내보내기
         * @description 여행 확정 전 방장이 멤버를 내보내면 해당 멤버에게 알리고 같은 글에 다시 신청할 수 없게 합니다.
         */
        delete: operations["removeRecruitmentMember"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/members/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 모집 참여 취소
         * @description 여행 확정 전 본인이 참여를 취소하면 방장에게 알립니다. 같은 글에 다시 신청할 수 있습니다.
         */
        delete: operations["leaveRecruitment"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/{recruitmentId}/trip": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 여행 확정
         * @description 방장 외 멤버가 한 명 이상이면 확정할 수 있습니다. 대기 신청을 마감하고 여행지·기간·멤버를 반영한 여행을 생성합니다. 확정 시점의 모집 멤버에게 생성한 여행 ID를 담은 알림을 보냅니다.
         */
        post: operations["confirmRecruitment"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/joined": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 내가 멤버로 참여한 모집글 조회 */
        get: operations["listJoinedRecruitments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /** 내가 작성한 모집글 조회 */
        get: operations["listMyRecruitments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/recruitments/recommendations": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 여행 스타일 기반 모집글 추천
         * @description 내 프로필과 모집글에 저장된 여행 스타일을 비교합니다.
         */
        get: operations["listRecommendedRecruitments"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 참여 중인 채팅방 목록 조회
         * @description 현재 참여 중인 여행·동행 방을 최근 메시지순으로 조회합니다.
         *     종료된 방도 목록에 포함하며 roomStatus로 메시지 전송 가능 여부를 구분합니다.
         *     현재 참여 시점부터 볼 수 있는 메시지만 반영하며 읽은 위치를 변경하지 않습니다.
         *     보이는 메시지가 없는 방은 목록 뒤에 최근 참여순으로 표시합니다.
         */
        get: operations["listMyRooms"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms/{roomId}/members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 방 멤버 목록 조회
         * @description 방에 참여 중인 회원이 멤버의 닉네임·프로필 이미지·참여 상태를 조회합니다.
         *     나간 멤버도 포함하므로 지난 메시지의 senderId로 보낸 사람을 찾을 수 있습니다.
         */
        get: operations["findMembers"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms/{roomId}/members/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 채팅방 나가기
         * @description 참여 중인 방에서 나갑니다. 멤버 기록은 정산을 위해 남고, 유효한 초대 코드로 다시 참여할 수 있습니다. 나간 뒤로는 이 방의 실시간 이벤트를 받지 않고, 같은 회원의 다른 화면으로 ROOM_LEFT 이벤트가 전달됩니다.
         */
        delete: operations["leave"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms/{roomId}/messages": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 놓친 메시지 조회
         * @description afterId 이후 메시지를 ID 오름차순으로 조회합니다. 입장 이후 메시지만 조회됩니다.
         *     응답 개수가 size와 같으면 마지막 messageId를 afterId로 다시 요청합니다.
         */
        get: operations["findAfter"];
        put?: never;
        /**
         * 메시지 전송
         * @description 참여 중인 방에 메시지를 저장합니다. 저장되면 방에 참여 중인 회원(보낸 회원 포함)의
         *     실시간 채널로 MESSAGE_CREATED 이벤트가 전달됩니다.
         *     clientMessageId는 클라이언트가 만든 UUID로, 같은 값으로 다시 보내면 새로 저장하지 않고
         *     저장된 메시지를 같은 201로 돌려줍니다. 응답을 받지 못했으면 같은 clientMessageId로 재시도합니다.
         */
        post: operations["sendChatMessage"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms/{roomId}/messages/summary": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 채팅 메시지 요약 조회
         * @description 참여 중인 방에서 읽은 위치 이후 다른 회원이 보낸 메시지 개수를 조회합니다.
         *     입장 전 메시지와 내가 보낸 메시지는 세지 않습니다. 읽은 위치를 기록한 적이 없으면 입장 후 메시지를 모두 셉니다.
         */
        get: operations["getChatMessageSummary"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/rooms/{roomId}/read-position": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 읽은 위치 기록
         * @description 참여 중인 방에서 마지막으로 본 메시지 ID를 기록합니다. 안 읽은 메시지 개수는 이 위치 이후로 셉니다.
         *     그 방에 있는 메시지만 기록할 수 있습니다. 지금 읽은 위치보다 앞선 값은 무시하므로
         *     늦게 도착한 요청이나 다른 기기의 요청이 위치를 되돌리지 않습니다. 같은 요청을 반복해도 204입니다.
         */
        patch: operations["advanceLastRead"];
        trace?: never;
    };
    "/api/trip-members": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 초대 코드로 여행 참여
         * @description 초대 링크의 코드로 여행 멤버가 되어 여행 채팅방에 들어갑니다. 나간 멤버도 유효한 코드로 다시 참여할 수 있고, 이미 참여 중이면 그대로 여행 ID를 응답합니다.
         */
        post: operations["joinTrip"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/trip-places/{tripPlaceId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        /**
         * 여행에 담긴 장소 삭제
         * @description 여행에 담긴 장소 한 건을 일정에서 삭제합니다. 삭제한 장소는 복구할 수 없습니다. 여행 채팅방에 참여 중인 멤버면 다른 멤버가 추가한 장소도 삭제할 수 있습니다.
         */
        delete: operations["deleteTripPlace"];
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/trip-places/{tripPlaceId}/position": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 여행에 담긴 장소의 일차와 순서 변경
         * @description 여행에 담긴 장소 한 건을 지정한 일차의 지정한 순서에 놓습니다. 같은 일차를 보내면 그 안에서 순서만 바뀝니다. 일차와 순서는 항상 함께 보냅니다. 일차를 null로 보내면 일차 미정으로 옮기고, 순서가 장소 수보다 크면 마지막에 놓습니다. 여행 채팅방에 참여 중인 멤버면 다른 멤버가 추가한 장소도 옮길 수 있습니다.
         */
        patch: operations["moveTripPlace"];
        trace?: never;
    };
    "/api/trips": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 여행 목록 조회
         * @description 로그인한 회원이 볼 수 있는 여행을 나중에 만든 여행부터 조회합니다. 여행 채팅방에 참여 중인 멤버가 볼 수 있습니다. 지난 여행도 포함합니다.
         */
        get: operations["listMyTrips"];
        put?: never;
        /**
         * 여행 생성
         * @description 로그인한 회원이 여행을 만듭니다. 여행 채팅방을 함께 만들고 만든 회원을 첫 멤버로 넣습니다. 기간과 선택값인 여행 이름을 받습니다. 생성 화면은 고른 목적지로 "제주 여행" 같은 기본 이름을 만들어 보냅니다. 이름을 생략하거나 비우면 이름 없이 만들어집니다.
         */
        post: operations["createTrip"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/trips/{tripId}": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 여행 조회
         * @description 로그인한 회원이 볼 수 있는 여행 하나를 조회합니다. 여행 채팅방에 참여 중인 멤버가 볼 수 있습니다. 볼 수 없는 여행은 없는 여행과 같이 404로 응답합니다.
         */
        get: operations["getTrip"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 여행 수정
         * @description 여행 이름을 바꿉니다. 바꿀 필드만 보내며, 보내지 않은 필드는 그대로 둡니다. 빈 이름을 보내면 이름 없는 여행이 됩니다. 여행 채팅방에 참여 중인 멤버가 수정할 수 있습니다. 수정할 수 없는 여행은 없는 여행과 같이 404로 응답합니다.
         */
        patch: operations["updateTrip"];
        trace?: never;
    };
    "/api/trips/{tripId}/custom-places": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 지도에서 고른 장소를 여행에 직접 추가
         * @description 장소 검색에 없는 곳을 회원이 지도에서 고른 위치(WGS84 위도·경도)와 직접 입력한 이름으로 여행에 추가합니다. 서버는 외부 서비스에서 이름이나 주소를 채우지 않습니다. 직접 추가한 장소는 이 여행에만 담기고 장소 검색 결과에는 나오지 않으며, 같은 위치와 이름으로 다시 추가해도 따로 저장됩니다. 추가 권한과 일차·메모 기준은 여행에 장소 추가와 같습니다.
         */
        post: operations["addTripCustomPlace"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/trips/{tripId}/invitation": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 여행 초대 링크 조회
         * @description 지금 쓸 수 있는 초대 코드를 조회합니다. 발급한 적이 없거나 만료됐으면 code가 null이며, 이때 화면은 초대 링크 발급을 요청합니다. 코드를 새로 만들지 않습니다.
         */
        get: operations["getTripInvitation"];
        put?: never;
        /**
         * 여행 초대 링크 발급
         * @description 친구에게 보낼 초대 코드를 발급합니다. 여행마다 링크는 하나이며, 7일 동안 유효합니다. 유효한 코드가 있으면 같은 코드를 돌려주고, 없거나 만료됐으면 새 코드로 바꿔 돌려줍니다. 여행 채팅방에 참여 중인 멤버면 누구나 발급할 수 있습니다.
         */
        post: operations["issueTripInvitation"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/trips/{tripId}/places": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 여행에 담긴 장소 목록 조회
         * @description 여행에 담긴 장소를 한 번에 조회합니다. 장소 검색으로 추가한 관광공사 장소(TOUR)와 상가 데이터의 가게(STORE), 지도에서 직접 추가한 장소(CUSTOM)를 함께 돌려주며, 일차 순서대로, 일차 미정 장소는 마지막에, 같은 일차 안에서는 정한 순서로 정렬합니다. 순서를 정한 뒤에 추가한 장소는 그 일차의 마지막에 나옵니다. 저장된 정보로 응답합니다. 여행 채팅방에 참여 중인 멤버가 볼 수 있습니다.
         */
        get: operations["listTripPlaces"];
        put?: never;
        /**
         * 여행에 장소 추가
         * @description 장소 검색에서 고른 장소를 여행에 추가합니다. 출처와 장소 ID만 받고, 이름·분류·주소·좌표는 서버에 저장된 장소의 정보를 사용합니다. 같은 장소를 한 여행에 여러 번 추가할 수 있습니다. 여행 채팅방에 참여 중인 멤버가 추가할 수 있습니다.
         */
        post: operations["addTripPlace"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/users/me": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 회원 정보 조회
         * @description 현재 로그인한 회원의 정보를 조회합니다. 가입 시각은 UTC로 반환하고 성별·생일·출생연도·프로필 이미지가 미설정이면 null을 반환합니다.
         */
        get: operations["me"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 내 프로필 부분 수정
         * @description 닉네임·프로필 이미지·성별·생일·출생연도를 변경하거나 초기 안내 열람을 기록할 수 있습니다. 생략한 필드는 유지하고, 선택 정보에 null을 전달하면 제거합니다. 닉네임은 null로 변경할 수 없습니다. 회원 ID·이메일·권한 등 허용하지 않은 필드를 포함하면 요청을 거절합니다.
         */
        patch: operations["updateProfile"];
        trace?: never;
    };
    "/api/users/me/login-methods": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 로그인 수단 조회
         * @description 비밀번호 로그인 가능 여부와 실제로 연결된 소셜 공급자만 반환합니다. 공급자 회원 ID·토큰·해시는 노출하지 않습니다.
         */
        get: operations["loginMethods"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/users/me/profile-image": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        get?: never;
        put?: never;
        /**
         * 내 프로필 사진 업로드
         * @description JPEG·PNG를 512px 정사각형 JPEG로 변환해 저장하고 변경된 회원 정보를 반환합니다. 이전 업로드 사진은 교체합니다.
         */
        post: operations["uploadProfileImage"];
        delete?: never;
        options?: never;
        head?: never;
        patch?: never;
        trace?: never;
    };
    "/api/users/me/travel-style": {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        /**
         * 내 여행 스타일 조회
         * @description 활성 질문과 본인의 응답을 표시 순서대로 반환합니다. 미응답 점수는 null입니다.
         */
        get: operations["getMyTravelStyle"];
        put?: never;
        post?: never;
        delete?: never;
        options?: never;
        head?: never;
        /**
         * 내 여행 스타일 수정
         * @description planning, daily-pace, time-together, spending 네 문항을 모두 1~5점으로 제출합니다. 부분 저장과 null 응답은 거절합니다.
         */
        patch: operations["updateMyTravelStyle"];
        trace?: never;
    };
}
export type webhooks = Record<string, never>;
export interface components {
    schemas: {
        AccountDeletionRequest: {
            /** @description ACCOUNT_DELETION 본인 확인에서 발급한 일회성 증명 */
            accountProof: string;
        };
        AccountVerificationConfirmRequest: {
            /**
             * @description 메일로 받은 6자리 숫자 문자열
             * @example 012345
             */
            code: string;
            /**
             * @description 발급 시와 같은 목적
             * @example PASSWORD_CHANGE
             * @enum {string}
             */
            purpose: "PASSWORD_CHANGE" | "ACCOUNT_DELETION";
            /**
             * Format: uuid
             * @description 발급 API가 반환한 verificationId
             */
            verificationId: string;
        };
        AccountVerificationConfirmResponse: {
            /** @description 회원·현재 이메일·목적에 묶인 일회성 난수 증명. 가입용 증명·로그인 토큰이 아님 */
            accountProof: string;
            /**
             * Format: int64
             * @description 증명 만료까지 남은 초
             */
            expiresInSeconds: number;
            /** @enum {string} */
            purpose: "PASSWORD_CHANGE" | "ACCOUNT_DELETION";
        };
        AccountVerificationRequest: {
            /**
             * @description 본인 확인 목적. 회원·이메일은 인증된 계정에서 결정
             * @example PASSWORD_CHANGE
             * @enum {string}
             */
            purpose: "PASSWORD_CHANGE" | "ACCOUNT_DELETION";
        };
        AccountVerificationResponse: {
            /**
             * Format: int64
             * @description 코드 만료까지 남은 초
             */
            expiresInSeconds: number;
            /** @enum {string} */
            purpose: "PASSWORD_CHANGE" | "ACCOUNT_DELETION";
            /**
             * Format: int64
             * @description 같은 회원이 어느 목적이든 다시 발송하기 전 대기 초
             */
            resendAfterSeconds: number;
            /** @description 확인 요청을 식별하는 UUID */
            verificationId: string;
        };
        AddTripCustomPlaceRequest: {
            /**
             * Format: int32
             * @description 일차. 1부터 여행의 마지막 날까지. 생략하면 일차 미정
             * @example 2
             */
            day?: number | null;
            /**
             * @description 지도에서 고른 위치의 위도(WGS84)
             * @example 33.4996213
             */
            latitude: number;
            /**
             * @description 지도에서 고른 위치의 경도(WGS84)
             * @example 126.5311884
             */
            longitude: number;
            /**
             * @description 메모. 선택값이며 255자 이내
             * @example 체크인 4시
             */
            memo?: string | null;
            /**
             * @description 회원이 직접 입력한 장소 이름. 100자 이내
             * @example 숙소 (에어비앤비)
             */
            name: string;
        };
        AddTripPlaceRequest: {
            /**
             * Format: int32
             * @description 일차. 1부터 여행의 마지막 날까지. 생략하면 일차 미정
             * @example 2
             */
            day?: number | null;
            /**
             * @description 메모. 선택값이며 255자 이내
             * @example 오전에 가기
             */
            memo?: string | null;
            /**
             * @description 장소 출처. TOUR는 관광공사 장소, STORE는 상가 데이터의 가게. 생략하면 TOUR
             * @default TOUR
             * @example STORE
             * @enum {string|null}
             */
            source?: "TOUR" | "STORE" | null;
            /**
             * @description 출처의 장소 ID. 검색 응답의 ID를 그대로 보냄
             * @example MA0101202510A0009370
             */
            sourceId: string;
        };
        AddTripPlaceResponse: {
            /**
             * Format: int64
             * @description 추가된 여행 장소 ID
             * @example 31
             */
            tripPlaceId: number;
        };
        Answer: {
            /** @example planning */
            code: string;
            /** Format: int32 */
            score: number;
        };
        /**
         * @description 백엔드에 정의된 업무·공통 오류 코드. Spring 기본 요청 오류와 향후 추가 코드는 별도 문자열로 받을 수 있습니다.
         * @enum {string}
         */
        ApiErrorCode:
            | "ACCESS_DENIED"
            | "ACCOUNT_DELETION_CONFLICT"
            | "ACCOUNT_DELETION_UNAVAILABLE"
            | "ACCOUNT_PROOF_ALREADY_USED"
            | "ACCOUNT_PROOF_EXPIRED"
            | "ACCOUNT_PROOF_INVALID"
            | "ACCOUNT_VERIFICATION_NOT_ALLOWED"
            | "AUTHENTICATION_REVOKED"
            | "AUTHENTICATION_UNAVAILABLE"
            | "CHAT_CLIENT_MESSAGE_ID_INVALID"
            | "CHAT_CONTENT_BLANK"
            | "CHAT_CONTENT_TOO_LONG"
            | "CHAT_MESSAGE_NOT_FOUND"
            | "COMPANION_CANCELLATION_UNAVAILABLE"
            | "COMPANION_CANDIDATE_UNAVAILABLE"
            | "COMPANION_PERIOD_ENDED"
            | "COMPANION_REQUEST_ALREADY_ANSWERED"
            | "COMPANION_REQUEST_NOT_FOUND"
            | "COMPANION_SEARCH_CLOSED"
            | "COMPANION_SEARCH_CONFIRMED"
            | "COMPANION_SEARCH_DESTINATION_REQUIRED"
            | "COMPANION_SEARCH_EXPIRED"
            | "COMPANION_SEARCH_LIMIT_EXCEEDED"
            | "COMPANION_SEARCH_NOT_ENDED"
            | "COMPANION_SEARCH_NOT_FOUND"
            | "DESTINATION_UNAVAILABLE"
            | "EMAIL_ALREADY_REGISTERED"
            | "EMAIL_CODE_ALREADY_USED"
            | "EMAIL_CODE_ATTEMPTS_EXCEEDED"
            | "EMAIL_CODE_EXPIRED"
            | "EMAIL_CODE_INVALID"
            | "EMAIL_DELIVERY_DISABLED"
            | "EMAIL_DELIVERY_FAILED"
            | "EMAIL_RATE_LIMITED"
            | "EMAIL_REQUEST_SUPERSEDED"
            | "EMAIL_VERIFICATION_UNAVAILABLE"
            | "INTERNAL_SERVER_ERROR"
            | "INVALID_CREDENTIALS"
            | "INVALID_CSRF_TOKEN"
            | "INVALID_INPUT"
            | "LOGIN_ATTEMPTS_UNAVAILABLE"
            | "LOGIN_RATE_LIMITED"
            | "NOTIFICATION_CONTENT_INVALID"
            | "NOTIFICATION_DELETED"
            | "NOTIFICATION_EVENT_KEY_INVALID"
            | "NOTIFICATION_NOT_FOUND"
            | "NOTIFICATION_RECEIVER_INVALID"
            | "NOTIFICATION_TARGET_INVALID"
            | "NOTIFICATION_TYPE_REQUIRED"
            | "PASSWORD_CHANGE_CONFLICT"
            | "PASSWORD_CHANGE_NOT_ALLOWED"
            | "PASSWORD_CHANGE_UNAVAILABLE"
            | "PASSWORD_POLICY_VIOLATION"
            | "PASSWORD_RESET_CONFLICT"
            | "PASSWORD_RESET_PROOF_ALREADY_USED"
            | "PASSWORD_RESET_PROOF_EXPIRED"
            | "PASSWORD_RESET_PROOF_INVALID"
            | "PASSWORD_RESET_UNAVAILABLE"
            | "PLACE_NAME_REQUIRED"
            | "PLACE_NAME_TOO_LONG"
            | "PLACE_NOT_FOUND"
            | "REFRESH_TOKEN_INVALID"
            | "REFRESH_TOKEN_REUSED"
            | "ROOM_ACCESS_DENIED"
            | "ROOM_CLOSED"
            | "ROOM_NOT_FOUND"
            | "SIGNUP_PROOF_ALREADY_USED"
            | "SIGNUP_PROOF_EXPIRED"
            | "SIGNUP_PROOF_INVALID"
            | "SIGNUP_UNAVAILABLE"
            | "SOCIAL_ACCOUNT_CONFLICT"
            | "SOCIAL_AUTH_CANCELLED"
            | "SOCIAL_AUTH_FAILED"
            | "SOCIAL_AUTH_INVALID"
            | "SOCIAL_AUTH_UNAVAILABLE"
            | "SOCIAL_EMAIL_REQUIRED"
            | "SOCIAL_PROVIDER_DISABLED"
            | "SOCIAL_RETURN_PATH_INVALID"
            | "SOCIAL_SIGNUP_INVALID"
            | "TRAVEL_PERIOD_END_BEFORE_START"
            | "TRAVEL_STYLE_REQUIRED"
            | "TRIP_DAY_OUT_OF_RANGE"
            | "TRIP_DESTINATION_REQUIRED"
            | "TRIP_DESTINATION_UNAVAILABLE"
            | "TRIP_INVITATION_NOT_FOUND"
            | "TRIP_NOT_FOUND"
            | "TRIP_PERIOD_REQUIRED"
            | "TRIP_PLACE_MEMO_TOO_LONG"
            | "TRIP_PLACE_NOT_FOUND"
            | "TRIP_ROOM_ALREADY_LINKED"
            | "TRIP_TITLE_TOO_LONG"
            | "UNAUTHENTICATED"
            | "USER_ACCOUNT_CHANGE_CONFLICT"
            | "USER_ACCOUNT_NOT_FOUND"
            | "USER_BIRTH_DATE_INVALID"
            | "USER_BIRTH_YEAR_INVALID"
            | "USER_EMAIL_ALREADY_REGISTERED"
            | "USER_NICKNAME_INVALID"
            | "USER_NICKNAME_REQUIRED"
            | "USER_NICKNAME_TOO_LONG"
            | "USER_PASSWORD_CHANGE_NOT_ALLOWED"
            | "USER_PASSWORD_HASH_INVALID"
            | "USER_PROFILE_IMAGE_INVALID"
            | "USER_PROFILE_IMAGE_URL_INVALID"
            | "USER_PROFILE_IMAGE_URL_TOO_LONG"
            | "USER_SOCIAL_ACCOUNT_CONFLICT"
            | "USER_SOCIAL_ACCOUNT_INVALID";
        ApiProblem: {
            /** @example UNAUTHENTICATED */
            code: components["schemas"]["ApiErrorCode"] | string;
            /** @example Authentication is required */
            detail: string;
            errors?: components["schemas"]["FieldError"][];
            /**
             * Format: uri-reference
             * @example /api/users/me
             */
            instance: string;
            /**
             * Format: int32
             * @description INVALID_CREDENTIALS 로그인 실패 후 해당 이메일의 남은 시도 횟수. IP 제한 횟수는 공개하지 않음
             * @example 4
             */
            remainingAttempts?: number;
            /**
             * Format: int64
             * @description 재시도 대기가 있는 429 응답에만 포함하는 대기 초. Retry-After 헤더와 같은 값
             */
            retryAfterSeconds?: number;
            /**
             * Format: int32
             * @example 401
             */
            status: number;
            /** @example Unauthorized */
            title: string;
            /**
             * Format: uri
             * @description 생략하면 about:blank로 해석합니다.
             */
            type?: string;
        };
        Candidate: {
            /**
             * Format: int32
             * @description 후보가 공개한 만 나이. 비공개 또는 프로필 미입력 시 null
             */
            age: number | null;
            canRequest?: boolean;
            direction?: components["schemas"]["Direction"] | null;
            /** Format: date */
            endDate: string;
            expirationReason?: components["schemas"]["ExpirationReason"] | null;
            /** @description 후보가 공개한 성별. 비공개 또는 프로필 미입력 시 null */
            gender: components["schemas"]["Gender"] | null;
            introduction: string | null;
            nickname: string;
            /** Format: int32 */
            overlapDays: number;
            /** Format: date */
            overlapEndDate: string;
            /** Format: date */
            overlapStartDate: string;
            profileImageUrl: string | null;
            /** Format: int64 */
            requestId?: number | null;
            requestStatus?: components["schemas"]["CompanionRequestStatus"] | null;
            /** Format: int64 */
            searchId: number;
            /** Format: date */
            startDate: string;
            title: string | null;
            /** @description 4문항 비교 결과. 날짜순 조회에서 응답이 부족하면 null */
            travelStyleMatch: components["schemas"]["TravelStyleMatchResponse"] | null;
            /** Format: date-time */
            updatedAt: string;
        };
        ChangeCompanionSearchStatusRequest: {
            /** @description ACTIVE는 모집 재개, CLOSED는 모집 종료. CONFIRMED는 요청 수락으로만 전환되며 직접 지정할 수 없습니다. 동행 확정된 모집의 상태는 변경할 수 없습니다. */
            status: components["schemas"]["CompanionSearchStatus"];
        };
        ChatMessageRequest: {
            /**
             * @description 클라이언트가 만든 UUID. 재시도할 때 같은 값을 보낸다
             * @example 6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10
             */
            clientMessageId: string;
            /**
             * @description 메시지 본문. 공백만으로는 보낼 수 없고 500자 이하
             * @example 안녕
             */
            content: string;
        };
        ChatMessageResponse: {
            /**
             * @description 클라이언트가 전송할 때 만든 UUID. 시스템 메시지는 null
             * @example 6f1c2b6e-8a57-4b7a-9d3e-2f4a1c7e9b10
             */
            clientMessageId: string | null;
            /**
             * @description 메시지 본문
             * @example 안녕
             */
            content: string;
            /**
             * Format: date-time
             * @description 서버 저장 시각(UTC)
             * @example 2026-11-07T10:00:00Z
             */
            createdAt: string;
            /**
             * Format: int64
             * @description 메시지 ID. 다음 조회의 afterId로 사용
             * @example 101
             */
            messageId: number;
            /**
             * Format: int64
             * @description 방 ID
             * @example 7
             */
            roomId: number;
            /**
             * Format: int64
             * @description 보낸 회원 ID. 시스템 메시지는 null
             * @example 1
             */
            senderId: number | null;
        };
        ChatMessageSummaryResponse: {
            /**
             * Format: int64
             * @description 개수를 센 시점의 방의 마지막 메시지 ID. 이보다 뒤에 받은 메시지는 개수에 포함되지 않음. 메시지가 없으면 0
             * @example 10
             */
            lastMessageId: number;
            /**
             * Format: int64
             * @description 읽은 위치 이후 다른 회원이 보낸 메시지 개수. 입장 전 메시지와 내가 보낸 메시지는 세지 않음
             * @example 3
             */
            unreadCount: number;
        };
        CompanionCandidateListResponse: {
            candidates: components["schemas"]["Candidate"][];
            hasNext: boolean;
        };
        /** @enum {string} */
        CompanionMatchingStatus:
            "NOT_REQUESTED" | "PENDING" | "PROCESSING" | "RETRY" | "SUCCEEDED" | "SKIPPED";
        CompanionMatchingStatusResponse: {
            /**
             * Format: int64
             * @description 현재 모집 조건 버전. 이전 버전의 완료 응답과 구분합니다.
             */
            matchingRevision: number;
            /** Format: int64 */
            searchId: number;
            /**
             * @description 탐색 상태와 구분되는 현재 모집 상태입니다. 기간이 만료된 모집은 EXPIRED입니다.
             * @enum {string}
             */
            searchStatus: "ACTIVE" | "CLOSED" | "CONFIRMED" | "EXPIRED";
            /** @description 최초 탐색 상태. SUCCEEDED는 탐색 완료이며 후보 존재나 동행 확정을 의미하지 않습니다. NOT_REQUESTED는 현재 조건의 작업 없음, SKIPPED는 종료·만료·기존 지역 등으로 탐색 불가입니다. */
            status: components["schemas"]["CompanionMatchingStatus"];
        };
        CompanionRequestResponse: {
            candidate: components["schemas"]["RequestCandidate"] | null;
            /** Format: int64 */
            candidateSearchId: number;
            /** @enum {string} */
            direction: "SENT" | "RECEIVED";
            /** @description 만료된 요청의 사유. 그 외에는 null */
            expirationReason: components["schemas"]["ExpirationReason"] | null;
            /** Format: int64 */
            requestId: number;
            /**
             * Format: int64
             * @description 수락 시 생성된 채팅방 ID. 확정 취소 후에도 유지됩니다. 수락 전 또는 채팅 연결 전의 과거 요청은 null
             */
            roomId: number | null;
            /** Format: int64 */
            searchId: number;
            /** @enum {string} */
            status: "PENDING" | "ACCEPTED" | "REJECTED" | "EXPIRED" | "CANCELLED";
        };
        /** @enum {string} */
        CompanionRequestStatus: "PENDING" | "ACCEPTED" | "REJECTED" | "EXPIRED" | "CANCELLED";
        CompanionSearchListResponse: {
            searches: components["schemas"]["CompanionSearchResponse"][];
        };
        CompanionSearchResponse: {
            /**
             * Format: int64
             * @description 기존 자유 입력 등록이면 null
             */
            destinationId: number | null;
            /** Format: date */
            endDate: string;
            /** Format: int64 */
            id: number;
            introduction: string | null;
            /** @description 기존 자유 입력 등록의 지역명 */
            legacyRegion: string | null;
            /**
             * Format: int64
             * @description 현재 모집 조건 버전
             */
            matchingRevision?: number;
            /** @description 현재 조건의 최초 탐색 상태. 후보 목록은 별도 조회합니다. */
            matchingStatus?: components["schemas"]["CompanionMatchingStatus"];
            preferredGender: components["schemas"]["Gender"] | null;
            /** Format: int32 */
            preferredMaxAge: number | null;
            /** Format: int32 */
            preferredMinAge: number | null;
            showAge: boolean;
            showGender: boolean;
            /** Format: date */
            startDate: string;
            /**
             * @description 한국 시간 기준 종료일 다음 날부터 ACTIVE와 CLOSED는 EXPIRED로 표시합니다. 동행 확정된 CONFIRMED는 유지합니다.
             * @enum {string}
             */
            status: "ACTIVE" | "CLOSED" | "CONFIRMED" | "EXPIRED";
            title: string | null;
            /** @description 모집에 저장된 4문항 점수. 기존 미설정 모집은 빈 객체이며 수정으로 보완해야 합니다. */
            travelStyle: {
                [key: string]: number;
            };
            /** Format: date-time */
            updatedAt: string;
        };
        /** @enum {string} */
        CompanionSearchStatus: "ACTIVE" | "CLOSED" | "CONFIRMED";
        ConfirmRecruitmentResponse: {
            /**
             * Format: int64
             * @description 확정된 여행 ID
             */
            tripId: number;
        };
        CreateTripRequest: {
            /**
             * Format: int64
             * @description 국내 여행지 목록(GET /api/destinations)에서 고른 여행지 ID
             * @example 3
             */
            destinationId: number;
            /**
             * Format: date
             * @description 여행 종료일. 시작일과 같거나 이후
             * @example 2026-12-04
             */
            endDate: string;
            /**
             * Format: date
             * @description 여행 시작일
             * @example 2026-12-01
             */
            startDate: string;
            /**
             * @description 여행 이름. 생성 화면이 고른 목적지로 기본 이름을 만들어 보낸다. 앞뒤 공백을 지운 뒤 최대 30자(이모지도 한 글자). 생략하거나 비어 있으면 이름 없이 저장
             * @example 제주 여행
             */
            title?: string | null;
        };
        CreateTripResponse: {
            /**
             * Format: int64
             * @description 생성된 여행 ID
             * @example 12
             */
            tripId: number;
        };
        CurrentTripInvitationResponse: {
            /**
             * @description 지금 쓸 수 있는 초대 코드. 발급한 적이 없거나 만료됐으면 null이며, 이때 화면은 초대 링크 발급을 요청한다
             * @example k3Xv9qLm2Tz8RwYb7NfA
             */
            code: string | null;
        };
        CurrentUserResponse: {
            /**
             * Format: date
             * @description 생일. 연도만 등록된 기존 계정은 null
             */
            birthDate: string | null;
            /**
             * Format: int32
             * @description 미설정이면 null
             */
            birthYear: number | null;
            /**
             * Format: date-time
             * @description 가입 시각(UTC)
             * @example 2026-11-10T12:00:00Z
             */
            createdAt: string;
            /** @example user@example.com */
            email: string | null;
            /** @description 미설정이면 null */
            gender: components["schemas"]["Gender"] | null;
            /** @example 여행자 */
            nickname: string;
            profileImageUrl: string | null;
            /** @description 초기 프로필 안내를 이미 본 회원인지 여부 */
            profileSetupSeen: boolean;
            /** @enum {string} */
            role: "USER" | "ADMIN";
            /**
             * Format: int64
             * @example 1
             */
            userId: number;
        };
        DestinationListResponse: {
            destinations: components["schemas"]["DestinationSummary"][];
        };
        DestinationSummary: {
            /** Format: int64 */
            id: number;
            name: string;
        };
        /** @enum {string} */
        Direction: "SENT" | "RECEIVED";
        EmailRequest: {
            /**
             * Format: email
             * @description 앞뒤 공백 제거 후 ASCII 이메일을 소문자로 정규화. 로컬 부분 최대 64자·도메인 라벨 최대 63자, 전체 최대 254자
             * @example user@example.com
             */
            email: string;
        };
        EmailVerificationConfirmRequest: {
            /**
             * @description 메일로 받은 6자리 숫자. 앞자리 0을 보존하는 문자열
             * @example 012345
             */
            code: string;
            /**
             * Format: email
             * @description 발급 시와 같은 이메일. 공백 제거 후 소문자로 정규화
             * @example user@example.com
             */
            email: string;
            /**
             * Format: uuid
             * @description 발급 API가 반환한 verificationId
             */
            verificationId: string;
        };
        EmailVerificationConfirmResponse: {
            /**
             * Format: int64
             * @description 가입용 증명이 만료될 때까지 남은 초
             */
            expiresInSeconds: number;
            /** @description 이 이메일의 가입에만 한 번 사용할 난수 증명. JWT·로그인 토큰이 아님 */
            signupProof: string;
        };
        /** @enum {string} */
        ExpirationReason:
            | "PERIOD_EXPIRED"
            | "RECRUITMENT_CLOSED"
            | "MATCH_CONFIRMED"
            | "CONDITIONS_CHANGED"
            | "DESTINATION_UNAVAILABLE"
            | "UNKNOWN";
        FieldError: {
            field: string;
            reason: string;
        };
        /** @enum {string} */
        Gender: "MALE" | "FEMALE";
        IssuedRequest: {
            /** Format: int64 */
            expiresInSeconds: number;
            /** Format: int64 */
            resendAfterSeconds: number;
            verificationId: string;
        };
        Item: {
            code: string;
            /**
             * Format: int32
             * @description 미응답이면 null
             */
            score: number | null;
        };
        JoinTripRequest: {
            /**
             * @description 초대 링크의 코드
             * @example k3Xv9qLm2Tz8RwYb7NfA
             */
            invitationCode: string;
        };
        JoinTripResponse: {
            /**
             * Format: int64
             * @description 참여한 여행 ID
             * @example 12
             */
            tripId: number;
        };
        LoginRateLimitedProblem: components["schemas"]["ApiProblem"] & {
            /** @enum {string} */
            code: "LOGIN_RATE_LIMITED";
            /**
             * Format: int64
             * @description 재시도 전 대기 초. Retry-After와 같은 양의 정수
             * @example 300
             */
            retryAfterSeconds: number;
            /**
             * Format: int32
             * @enum {integer}
             */
            status: 429;
        };
        LoginRequest: {
            /**
             * Format: email
             * @description 가입한 이메일. 앞뒤 공백 제거 후 소문자로 정규화
             * @example user@example.com
             */
            email: string;
            /** @description 가입한 비밀번호. 기존 계정의 8~128자 비밀번호도 공백·대소문자를 그대로 검증 */
            password: string;
            /**
             * @description true는 영속 쿠키, false는 Max-Age 없는 브라우저 세션 쿠키. 생략·null은 기존 동작인 true. 갱신 시에도 선택을 유지
             * @default true
             */
            rememberMe?: boolean | null;
        };
        LoginResponse: {
            /** @description API 요청의 Authorization 헤더로 전달하는 Access Token */
            accessToken: string;
            /**
             * Format: int64
             * @description 토큰 유효기간(초)
             * @example 900
             */
            expiresIn: number;
            /**
             * @description 인증 방식
             * @enum {string}
             */
            tokenType: "Bearer";
        };
        LoginUnauthorizedProblem: components["schemas"]["ApiProblem"] &
            (
                | {
                      /** @enum {string} */
                      code: "INVALID_CREDENTIALS";
                      /**
                       * Format: int32
                       * @description 해당 이메일의 남은 시도 횟수. 기본 정책에서 4, 3, 2, 1
                       * @example 4
                       */
                      remainingAttempts: number;
                  }
                | {
                      /** @enum {string} */
                      code: "UNAUTHENTICATED";
                  }
            );
        MoveTripPlaceRequest: {
            /**
             * Format: int32
             * @description 놓을 일차. 1부터 여행의 마지막 날까지. 일차 미정은 null로 보내며 생략할 수 없음
             * @example 2
             */
            day: number | null;
            /**
             * Format: int32
             * @description 놓을 일차에서의 순서. 1부터 시작하며 장소 수보다 크면 마지막
             * @example 1
             */
            order: number;
        };
        NotificationListResponse: {
            /** @description 본인의 삭제되지 않은 알림. ID 내림차순으로 정렬 */
            notifications: components["schemas"]["NotificationResponse"][];
        };
        NotificationResponse: {
            /**
             * @description 알림 생성 시 저장한 문구
             * @example New travel companion candidates were found for your recruitment.
             */
            content: string;
            /**
             * Format: date-time
             * @description 알림 생성 시각. UTC 기준
             * @example 2026-11-20T09:00:00Z
             */
            createdAt: string;
            /**
             * Format: int64
             * @description 알림 ID
             * @example 42
             */
            id: number;
            /**
             * @description 읽음 여부
             * @example false
             */
            isRead: boolean;
            /**
             * Format: int64
             * @description 연결 대상 ID. 연결 대상이 없으면 null
             * @example 12
             */
            targetId: number | null;
            /** @description 연결 대상 종류. 연결 대상이 없으면 null */
            targetType: components["schemas"]["NotificationTargetType"] | null;
            /** @description 알림 종류 */
            type: components["schemas"]["NotificationType"];
        };
        NotificationSummaryResponse: {
            /**
             * Format: int64
             * @description 삭제되지 않은 본인 알림의 전체 개수
             * @example 12
             */
            totalCount: number;
            /**
             * Format: int64
             * @description 삭제되지 않은 본인 알림 중 읽지 않은 개수
             * @example 3
             */
            unreadCount: number;
        };
        /** @enum {string} */
        NotificationTargetType:
            | "COMPANION_SEARCH"
            | "COMPANION_REQUEST"
            | "RECRUITMENT_CHAT"
            | "RECRUITMENT_APPLICATION"
            | "RECRUITMENT"
            | "TRIP";
        /** @enum {string} */
        NotificationType:
            | "WELCOME"
            | "COMPANION_MATCH_FOUND"
            | "COMPANION_REQUEST"
            | "COMPANION_ACCEPTED"
            | "COMPANION_REJECTED"
            | "COMPANION_CANCELLED"
            | "RECRUITMENT_CHAT_OPENED"
            | "RECRUITMENT_APPLIED"
            | "RECRUITMENT_ACCEPTED"
            | "RECRUITMENT_REJECTED"
            | "RECRUITMENT_PLAN_CHANGED"
            | "RECRUITMENT_MEMBER_LEFT"
            | "RECRUITMENT_MEMBER_REMOVED"
            | "RECRUITMENT_TRIP_CONFIRMED";
        PasswordChangeRequest: {
            /** @description PASSWORD_CHANGE 본인 확인에서 발급한 일회성 증명 */
            accountProof: string;
            /** @description 가입과 같은 8~24자, 대문자·숫자·특수문자 포함, 공백·숨김 문자 불가 정책. 공백 제거·대소문자 변환 없이 해시 처리 */
            newPassword: string;
        };
        PasswordResetConfirmResponse: {
            /**
             * Format: int64
             * @description 재설정 증명의 남은 유효기간(초)
             */
            expiresInSeconds: number;
            /** @description 코드를 확인한 이메일의 비밀번호 재설정에만 한 번 사용할 증명. 로그인 토큰이 아님 */
            resetProof: string;
        };
        PasswordResetRequest: {
            /**
             * Format: email
             * @description 코드를 확인한 이메일
             * @example user@example.com
             */
            email: string;
            /** @description 가입과 같은 8~24자, 대문자·숫자·특수문자 포함, 공백·숨김 문자 불가 정책. 공백 제거·대소문자 변환 없이 처리 */
            newPassword: string;
            /** @description 비밀번호 재설정 코드 확인에서 발급한 전용 일회성 증명 */
            resetProof: string;
        };
        /** @enum {string} */
        PlaceCategory:
            "ATTRACTION" | "CULTURE" | "ACTIVITY" | "LODGING" | "SHOPPING" | "RESTAURANT";
        PlaceSearchItemResponse: {
            /**
             * @description 주소. 출처에 없으면 null
             * @example 부산광역시 해운대구 송정해변로 62
             */
            address: string | null;
            /**
             * @description 분류
             * @example ATTRACTION
             * @enum {string}
             */
            category: "ATTRACTION" | "CULTURE" | "ACTIVITY" | "LODGING" | "SHOPPING" | "RESTAURANT";
            /**
             * @description 위도(WGS84)
             * @example 35.1786
             */
            latitude: number;
            /**
             * @description 경도(WGS84)
             * @example 129.1997
             */
            longitude: number;
            /**
             * @description 장소 이름
             * @example 송정해수욕장
             */
            name: string;
            /**
             * @description 출처. 여행에 담을 때 사용
             * @example TOUR
             * @enum {string}
             */
            source: "TOUR" | "STORE";
            /**
             * @description 출처의 장소 ID(관광공사 contentid 또는 상가업소번호). 여행에 담을 때 사용
             * @example 126081
             */
            sourceId: string;
            /**
             * @description 작은 사진 URL. 사진이 없으면 null
             * @example https://example.com/thumbnail.jpg
             */
            thumbnailUrl: string | null;
        };
        PlaceSearchResponse: {
            /** @description 검색된 장소 */
            places: components["schemas"]["PlaceSearchItemResponse"][];
        };
        ReadAllNotificationsRequest: {
            /**
             * @description 전체 읽음 처리에는 true만 허용
             * @example true
             * @constant
             */
            isRead: true;
        };
        ReadPositionRequest: {
            /**
             * Format: int64
             * @description 화면에서 마지막으로 본 메시지 ID. 지금 읽은 위치보다 앞선 값은 무시합니다
             * @example 120
             */
            lastReadMessageId: number;
        };
        RecruitmentApplicationResponse: {
            applicant: components["schemas"]["RecruitmentProfileResponse"];
            /** Format: int64 */
            applicationId: number;
            /**
             * Format: int64
             * @description 참여 신청 메시지 ID. 메시지 연결 전 신청은 null
             */
            messageId: number | null;
            /**
             * Format: int64
             * @description 수락·거절·신청 취소 결과 메시지 ID. 연결된 메시지가 없으면 null
             */
            outcomeMessageId: number | null;
            /** Format: int64 */
            recruitmentId: number;
            /** Format: int64 */
            roomId: number;
            /**
             * @description CONDITIONS_CHANGED는 여행지·기간 변경으로 취소된 신청, CLOSED는 여행 확정으로 마감된 신청입니다.
             * @enum {string}
             */
            status:
                | "PENDING"
                | "WITHDRAWN"
                | "ACCEPTED"
                | "REJECTED"
                | "CONDITIONS_CHANGED"
                | "CLOSED"
                | "EXPIRED";
        };
        RecruitmentChatResponse: {
            /** @description 참여 신청 전에는 null */
            application: components["schemas"]["RecruitmentApplicationResponse"] | null;
            guest: components["schemas"]["RecruitmentProfileResponse"];
            /**
             * @description 문의자의 모집 참여 상태
             * @enum {string}
             */
            participation: "NONE" | "HOST" | "PENDING" | "MEMBER" | "REMOVED";
            recruitment: components["schemas"]["RecruitmentSummaryResponse"];
            /** Format: int64 */
            roomId: number;
            viewerIsHost: boolean;
        };
        RecruitmentDetailResponse: {
            /**
             * @description 채팅 가능 여부와 제한 사유
             * @enum {string}
             */
            chatAccess:
                | "CAN_OPEN"
                | "EXISTING_ROOM"
                | "LOGIN_REQUIRED"
                | "OWN_POST"
                | "AGE_MISMATCH"
                | "GENDER_MISMATCH"
                | "UNAVAILABLE";
            description: string;
            /**
             * @description 조회자의 참여 상태
             * @enum {string}
             */
            participation: "NONE" | "HOST" | "PENDING" | "MEMBER" | "REMOVED";
            recruitment: components["schemas"]["RecruitmentSummaryResponse"];
            /**
             * Format: int64
             * @description 조회자가 참여 중인 대화방 ID
             */
            roomId: number | null;
            /**
             * Format: int64
             * @description 조회자가 접근할 수 있는 확정 여행 ID
             */
            tripId: number | null;
        };
        RecruitmentListResponse: {
            hasNext: boolean;
            recruitments: components["schemas"]["RecruitmentSummaryResponse"][];
        };
        RecruitmentMemberListResponse: {
            members: components["schemas"]["RecruitmentMemberResponse"][];
        };
        RecruitmentMemberResponse: {
            member: components["schemas"]["RecruitmentProfileResponse"];
            /**
             * Format: int64
             * @description 방장이 접근할 수 있는 1:1 채팅방 ID
             */
            roomId: number | null;
        };
        RecruitmentProfileResponse: {
            nickname: string;
            profileImageUrl: string | null;
            /** Format: int64 */
            userId: number;
        };
        RecruitmentSummaryResponse: {
            /**
             * Format: int32
             * @description 방장 포함 정원
             */
            capacity: number;
            /** @description 본문 앞 120자까지의 미리보기 */
            descriptionPreview: string;
            /** Format: int64 */
            destinationId: number;
            destinationName: string;
            /** Format: date */
            endDate: string;
            host: components["schemas"]["RecruitmentProfileResponse"];
            /**
             * Format: int32
             * @description 방장 포함 현재 인원
             */
            memberCount: number;
            preferredGender: components["schemas"]["Gender"] | null;
            /** Format: int32 */
            preferredMaxAge: number | null;
            /** Format: int32 */
            preferredMinAge: number | null;
            /** Format: int64 */
            recruitmentId: number;
            /** Format: date */
            startDate: string;
            /**
             * @description 미확정 모집은 여행 종료일 다음 날부터 EXPIRED로 표시합니다.
             * @enum {string}
             */
            status: "OPEN" | "CLOSED" | "CONFIRMED" | "EXPIRED";
            title: string;
            travelStyle: {
                [key: string]: number;
            };
        };
        /** @description 모집에만 저장하는 4문항 점수. 각 점수는 1~5의 정수입니다. */
        RecruitmentTravelStyleRequest: {
            /** Format: int32 */
            "daily-pace": number | null;
            /** Format: int32 */
            planning: number | null;
            /** Format: int32 */
            spending: number | null;
            /** Format: int32 */
            "time-together": number | null;
        };
        RequestCandidate: {
            /** Format: int32 */
            age: number | null;
            /** Format: date */
            endDate: string;
            gender: components["schemas"]["Gender"] | null;
            introduction: string | null;
            nickname: string;
            profileImageUrl: string | null;
            /** Format: date */
            startDate: string;
            title: string | null;
            travelStyleMatch: components["schemas"]["TravelStyleMatchResponse"] | null;
        };
        RespondCompanionRequest: {
            /** @enum {string} */
            status: "ACCEPTED" | "REJECTED";
        };
        RespondRecruitmentApplicationRequest: {
            /**
             * @description 방장의 수락 또는 거절
             * @enum {string}
             */
            status: "ACCEPTED" | "REJECTED";
        };
        RoomListResponse: {
            rooms: components["schemas"]["RoomSummaryResponse"][];
        };
        RoomMemberListResponse: {
            /** @description 방 멤버. 나간 멤버도 포함하며 순서는 보장하지 않음 */
            members: components["schemas"]["RoomMemberProfileResponse"][];
        };
        RoomMemberProfileResponse: {
            /**
             * @description 닉네임. 탈퇴한 회원은 '탈퇴한 회원'
             * @example 민수
             */
            nickname: string;
            /**
             * @description 프로필 이미지 주소. 없으면 null
             * @example /brand/avatars/traveler.svg
             */
            profileImageUrl: string | null;
            /** @description 참여 상태. JOINED는 참여 중, LEFT는 나감, KICKED는 내보내짐 */
            status: components["schemas"]["RoomMemberStatus"];
            /**
             * Format: int64
             * @description 회원 ID. 메시지의 senderId와 같은 값
             * @example 1
             */
            userId: number;
        };
        /** @enum {string} */
        RoomMemberStatus: "JOINED" | "LEFT" | "KICKED";
        /** @enum {string} */
        RoomStatus: "ACTIVE" | "CLOSED";
        RoomSummaryResponse: {
            /** @description 동행 상대 닉네임. 여행 방이면 null */
            companionNickname: string | null;
            /** @description 동행 상대 프로필 사진. 없거나 여행 방이면 null */
            companionProfileImageUrl: string | null;
            /** @description 현재 참여 이후 마지막 메시지. 없으면 null */
            lastMessage: string | null;
            /**
             * Format: date-time
             * @description 마지막 메시지 저장 시각(UTC). 없으면 null
             */
            lastMessageAt: string | null;
            /** Format: int64 */
            roomId: number;
            /** @description ACTIVE는 전송 가능, CLOSED는 기존 대화 조회와 읽음 처리만 가능 */
            roomStatus: components["schemas"]["RoomStatus"];
            roomType: components["schemas"]["RoomType"];
            /** @description 여행 이름. 이름이 없거나 동행 방이면 null */
            tripTitle: string | null;
            /**
             * Format: int64
             * @description 본인이 읽지 않은 다른 회원의 메시지 수
             */
            unreadCount: number;
        };
        /** @enum {string} */
        RoomType: "TRIP" | "COMPANION";
        SaveCompanionSearchRequest: {
            /** Format: int64 */
            destinationId: number;
            /** Format: date */
            endDate: string;
            /** @description 동행 소개글. 앞뒤 공백 제거 후 최대 200자. 수정 시 생략 또는 null이면 유지, 공백만 입력하면 삭제 */
            introduction?: string | null;
            /** @description 생략하거나 null이면 성별 무관 */
            preferredGender?: components["schemas"]["Gender"] | null;
            /**
             * Format: int32
             * @description 생략하거나 null이면 최대 나이 제한 없음
             */
            preferredMaxAge?: number | null;
            /**
             * Format: int32
             * @description 생략하거나 null이면 최소 나이 제한 없음
             */
            preferredMinAge?: number | null;
            /** @description 내 만 나이 공개 여부. 생략 또는 null이면 신규 등록은 비공개, 수정은 기존 설정 유지 */
            showAge?: boolean | null;
            /** @description 내 성별 공개 여부. 생략 또는 null이면 신규 등록은 비공개, 수정은 기존 설정 유지 */
            showGender?: boolean | null;
            /** Format: date */
            startDate: string;
            /** @description 동행 제목. 앞뒤 공백 제거 후 최대 80자. 생략하거나 비어 있으면 제목 없음 */
            title?: string | null;
            /** @description 모집에만 저장할 4문항 점수(1~5). 신규 등록에서 생략하면 프로필을 복사하고 수정에서 생략하면 모집 저장값을 유지합니다. */
            travelStyle?: components["schemas"]["RecruitmentTravelStyleRequest"] | null;
        };
        SaveRecruitmentRequest: {
            /**
             * Format: int32
             * @description 방장을 포함한 총인원
             */
            capacity: number;
            description: string;
            /** Format: int64 */
            destinationId: number;
            /** Format: date */
            endDate: string;
            preferredGender?: components["schemas"]["Gender"] | null;
            /** Format: int32 */
            preferredMaxAge?: number | null;
            /** Format: int32 */
            preferredMinAge?: number | null;
            /** Format: date */
            startDate: string;
            title: string;
            /** @description 문항 코드별 점수. 생략하면 작성 시 프로필을 복사하고 수정 시 모집글의 값을 유지합니다. */
            travelStyle?: {
                [key: string]: number;
            } | null;
        };
        SendCompanionRequest: {
            /** Format: int64 */
            candidateSearchId: number;
        };
        Signup: {
            /** @description 항상 false. 소셜 가입에 별도 인증 메일을 발송하지 않음 */
            emailVerificationRequired: boolean;
            /**
             * Format: int64
             * @description 가입 티켓 유효기간(초)
             */
            expiresInSeconds: number;
            /** @description 가입 API에 한 번 전달할 브라우저 바인딩 티켓 */
            signupTicket: string;
            /** @description 공급자가 동의받아 제공한 서비스 가입 이메일. 없으면 가입 티켓 대신 SOCIAL_EMAIL_REQUIRED 오류 */
            suggestedEmail?: string | null;
        };
        SignupRequest: {
            /**
             * Format: email
             * @description 인증한 이메일. 공백 제거 후 소문자로 정규화
             * @example user@example.com
             */
            email: string;
            /**
             * @description 앞뒤 공백 제거 후 1~50자. 제어·숨김 문자 불가
             * @example 여행자
             */
            nickname: string;
            /** @description 8~24자, 대문자·숫자·특수문자 포함, 공백·숨김 문자 불가. 공백 제거·대소문자 변환 없이 해시 처리 */
            password: string;
            /** @description 코드 검증 API에서 실제로 받은 43자 가입용 증명 */
            signupProof: string;
        };
        SignupResponse: {
            /**
             * Format: int64
             * @description 생성된 회원 ID. 가입은 자동 로그인을 수행하지 않음
             */
            userId: number;
        };
        SocialAuthStartRequest: {
            /**
             * @description 이메일 미제공 안내 후 재시도할 때 true. Naver 정보 제공 재동의 화면 요청
             * @default false
             */
            requestEmailConsent?: boolean;
            /**
             * @description 서버 허용 목록의 로컬 복귀 경로. 생략하면 /
             * @default /
             */
            returnPath?: string;
        };
        SocialAuthStartResponse: {
            /**
             * Format: uri
             * @description 응답을 받은 같은 브라우저에서 이동할 공급자 인증 주소
             */
            authorizationUrl: string;
            /**
             * Format: int64
             * @description 인증 요청 유효기간(초)
             */
            expiresInSeconds: number;
        };
        SocialExchangeResponse: {
            /** @description AUTHENTICATED일 때만 존재. Refresh는 HttpOnly 쿠키 */
            login?: components["schemas"]["LoginResponse"] | null;
            /** @description 이번 요청에서 새 회원을 생성했으면 true. 기존 회원 로그인·연결은 false */
            newlyRegistered?: boolean;
            /** @description SIGNUP_REQUIRED일 때만 존재. 가입 전 일반 서비스 토큰은 발급하지 않음 */
            signup?: components["schemas"]["Signup"] | null;
            /** @enum {string} */
            status: "AUTHENTICATED" | "SIGNUP_REQUIRED";
        };
        SocialProvidersResponse: {
            /** @description 서버에 활성화된 공급자만 반환. 클라이언트 ID·비밀값은 포함하지 않음 */
            providers: ("KAKAO" | "GOOGLE" | "NAVER")[];
        };
        SocialResultExchangeRequest: {
            /** @description 콜백 후 화면 fragment의 social_result 값. 일회성·브라우저 바인딩 */
            resultCode: string;
        };
        SocialSignupRequest: {
            /** @description 결과 교환에서 받은 가입 티켓 */
            signupTicket: string;
        };
        StyleItem: {
            /** Format: int32 */
            candidateScore: number;
            code: string;
            /** Format: int32 */
            difference: number;
            /** Format: int32 */
            myScore: number;
            /** @enum {string} */
            similarity: "SAME" | "SIMILAR" | "SOMEWHAT_DIFFERENT" | "DIFFERENT";
        };
        TravelStyleMatchResponse: {
            /** @enum {string} */
            category: "SIMILAR" | "NEEDS_DISCUSSION";
            items: components["schemas"]["StyleItem"][];
            /** Format: double */
            score: number;
        };
        TravelStyleResponse: {
            items: components["schemas"]["Item"][];
        };
        TripInvitationResponse: {
            /**
             * @description 초대 링크에 넣는 코드. 링크를 받은 사람이 이 코드로 여행에 참여한다
             * @example k3Xv9qLm2Tz8RwYb7NfA
             */
            code: string;
        };
        TripListResponse: {
            /** @description 볼 수 있는 여행. 나중에 만든 여행부터 정렬 */
            trips: components["schemas"]["TripSummaryResponse"][];
        };
        TripPlaceListResponse: {
            /** @description 여행에 담긴 장소. 일차 순서대로, 일차 미정은 마지막, 같은 일차 안에서는 정한 순서이며 새로 추가한 장소는 그 일차의 마지막 */
            places: components["schemas"]["TripPlaceResponse"][];
        };
        TripPlaceResponse: {
            /**
             * Format: int64
             * @description 장소를 추가한 회원 ID
             * @example 1
             */
            addedById: number;
            /**
             * @description 주소. 직접 추가한 장소이거나 출처에 주소가 없으면 null
             * @example 부산광역시 해운대구 송정해변로 62
             */
            address: string | null;
            /** @description 장소 분류. 직접 추가한 장소는 null */
            category: components["schemas"]["PlaceCategory"] | null;
            /**
             * Format: int32
             * @description 일차. 일차 미정이면 null
             * @example 1
             */
            day: number | null;
            /**
             * @description 위도(WGS84)
             * @example 35.1786
             */
            latitude: number;
            /**
             * @description 경도(WGS84)
             * @example 129.1997
             */
            longitude: number;
            /**
             * @description 메모. 없으면 null
             * @example 오전에 가기
             */
            memo: string | null;
            /**
             * @description 장소 이름
             * @example 송정해수욕장
             */
            name: string;
            /**
             * @description 장소 출처. TOUR는 관광공사 장소, STORE는 상가 데이터의 가게, CUSTOM은 지도에서 직접 추가한 장소
             * @example TOUR
             * @enum {string}
             */
            source: "TOUR" | "STORE" | "CUSTOM";
            /**
             * Format: int64
             * @description 여행 장소 ID
             * @example 31
             */
            tripPlaceId: number;
        };
        TripSummaryResponse: {
            /**
             * @description 영역의 동쪽 끝 경도
             * @example 129.305605
             */
            boundsEast: number;
            /**
             * @description 영역의 북쪽 끝 위도
             * @example 35.389041
             */
            boundsNorth: number;
            /**
             * @description 지도에 여행지 전체를 맞춰 보여 줄 영역의 남쪽 끝 위도. 먼 섬은 제외
             * @example 34.932748
             */
            boundsSouth: number;
            /**
             * @description 영역의 서쪽 끝 경도
             * @example 128.761718
             */
            boundsWest: number;
            /**
             * Format: int64
             * @description 여행을 만들 때 고른 여행지 ID. 지도 초기 위치에 쓰며 담을 장소의 지역을 제한하지 않는다
             * @example 2
             */
            destinationId: number;
            /**
             * @description 여행지 이름
             * @example 부산
             */
            destinationName: string;
            /**
             * Format: date
             * @description 여행 종료일
             * @example 2026-12-04
             */
            endDate: string;
            /**
             * Format: int64
             * @description 연결된 채팅방 ID. 혼자 가는 여행이면 null
             * @example 7
             */
            roomId: number | null;
            /**
             * Format: date
             * @description 여행 시작일
             * @example 2026-12-01
             */
            startDate: string;
            /**
             * @description 회원이 붙인 제목. 붙이지 않았으면 null
             * @example 제주 3박 4일
             */
            title: string | null;
            /**
             * Format: int64
             * @description 여행 ID
             * @example 12
             */
            tripId: number;
        };
        UpdateNotificationReadRequest: {
            /**
             * @description true는 읽음 처리, false는 읽지 않음 처리
             * @example true
             */
            isRead: boolean;
        };
        /** @description 여행 스타일 네 문항에 모두 1~5점으로 응답합니다. 응답 생략과 삭제는 허용하지 않습니다. */
        UpdateTravelStyleRequest: {
            answers: components["schemas"]["Answer"][];
        };
        UpdateTripRequest: {
            /**
             * @description 바꿀 여행 이름. 바꿀 때만 보낸다. 보내지 않거나 null이면 그대로 두고, 빈 문자열이면 이름을 지운다. 앞뒤 공백을 지운 뒤 최대 30자(이모지도 한 글자)
             * @example 부산 여행
             */
            title?: string | null;
        };
        UpdateTripResponse: {
            /**
             * @description 저장된 여행 이름. 앞뒤 공백을 지운 값이며 비웠으면 null
             * @example 부산 여행
             */
            title: string | null;
            /**
             * Format: int64
             * @description 여행 ID
             * @example 12
             */
            tripId: number;
        };
        /** @description 생략한 필드는 유지합니다. 선택 정보의 null은 삭제를 의미합니다. */
        UpdateUserProfileRequest: {
            /**
             * Format: date
             * @description 생일(YYYY-MM-DD), 오늘 이하의 실제 날짜. null이면 제거. birthYear와 동시에 전달할 수 없습니다.
             */
            birthDate?: string | null;
            /**
             * Format: int32
             * @description 양의 정수이며 현재 연도 이하. null이면 미설정
             */
            birthYear?: number | null;
            /** @description MALE 또는 FEMALE. null이면 미설정 */
            gender?: components["schemas"]["Gender"] | null;
            /**
             * @description 앞뒤 공백 제거 후 1~50자. 제어·숨김 문자와 null 불가
             * @example 제주 여행자
             */
            nickname?: string;
            /** @description HTTP(S) 이미지 URL 또는 기본 아바타 경로(/brand/avatars/{preset}.svg). null이면 제거 */
            profileImageUrl?: string | null;
            /** @description 초기 프로필 안내를 열면 true를 전달합니다. 한 번 기록하면 되돌릴 수 없습니다. */
            profileSetupSeen?: boolean;
        };
        /** @description JPEG 또는 PNG의 Base64 data URL. 디코딩 후 최대 2MB, 가로·세로 최대 4096px. */
        UploadProfileImageRequest: {
            dataUrl: string;
        };
        UserLoginMethodsResponse: {
            /** @description 비밀번호 로그인 수단이 등록되어 있는지 여부 */
            passwordEnabled: boolean;
            /** @description 현재 회원에게 실제로 연결된 소셜 로그인 공급자. 연결이 없으면 빈 배열 */
            socialProviders: ("KAKAO" | "GOOGLE" | "NAVER")[];
        };
    };
    responses: {
        /** @description 401: UNAUTHENTICATED 또는 AUTHENTICATION_REVOKED. 현재 DB 인증 버전과 다른 로그인은 거절. 재로그인 필요. WWW-Authenticate: Bearer */
        AccountAuthenticationRevoked: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE 또는 EMAIL_VERIFICATION_UNAVAILABLE. 코드 소비·증명 발급 결과가 불확실할 수 있어 자동 재시도하지 않고 새 코드 요청. SMTP 없이 기존 코드 확인 가능 */
        AccountConfirmationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT, ACCOUNT_PROOF_INVALID 또는 Spring 요청 오류. 현재 회원의 ACCOUNT_DELETION 증명 필요 */
        AccountDeletionBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: ACCOUNT_PROOF_ALREADY_USED 또는 ACCOUNT_DELETION_CONFLICT. 소비한 증명은 복원하지 않음. 활성 계정이 남아 있을 때만 재로그인 후 새 본인 확인으로 재시도 */
        AccountDeletionConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE(사전 회원 조회), EMAIL_VERIFICATION_UNAVAILABLE(증명 소비 결과 불확실) 또는 ACCOUNT_DELETION_UNAVAILABLE(DB 커밋 결과 불확실). 마지막 코드일 때만 Refresh 쿠키 만료. 로컬 로그인 상태 정리 후 완료 여부 불확실 상태를 표시하며 자동 재전송·자동 재가입하지 않음 */
        AccountDeletionUnavailable: {
            headers: {
                /** @description ACCOUNT_DELETION_UNAVAILABLE일 때만 sayroam_refresh 만료. 증명/사전 조회 단계의 503에서는 설정하지 않음 */
                "Set-Cookie"?: string;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 410: ACCOUNT_PROOF_EXPIRED. 없거나 만료된 증명 또는 현재 회원·이메일·목적·인증 버전의 증명이 없음. 새 본인 확인 필요 */
        AccountProofExpired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 403: ACCESS_DENIED, INVALID_CSRF_TOKEN 또는 ACCOUNT_VERIFICATION_NOT_ALLOWED. 활성 계정의 인증된 대표 이메일이 필요 */
        AccountVerificationForbidden: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE, EMAIL_DELIVERY_DISABLED 또는 EMAIL_VERIFICATION_UNAVAILABLE. 회원 DB·SMTP 설정·Redis 문제. 발급 결과가 불확실하면 자동 재시도하지 않고 제한 시간 이후 새 코드 요청 */
        AccountVerificationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE. 회원 DB 또는 Refresh Redis 저장소 장애. 성공 응답 없이 거절하며 갱신 결과가 불확실할 수 있으므로 자동 재시도하지 않음 */
        AuthenticationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT 또는 Spring 요청 오류. 검증 실패 시 errors 포함 */
        BadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: CHAT_CLIENT_MESSAGE_ID_INVALID(UUID 형식 아님), CHAT_CONTENT_BLANK(내용 없음), CHAT_CONTENT_TOO_LONG(500자 초과) 또는 Spring 요청 오류 */
        ChatMessageBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: CHAT_MESSAGE_NOT_FOUND. 없는 메시지이거나 다른 방의 메시지. 둘을 구분하지 않음 */
        ChatMessageNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_CANCELLATION_UNAVAILABLE(확정된 동행이 아님), COMPANION_PERIOD_ENDED(함께하는 일정 종료) */
        CompanionCancellationConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_EXPIRED(여행 기간 만료), COMPANION_SEARCH_CLOSED(종료), COMPANION_SEARCH_CONFIRMED(동행 확정), COMPANION_SEARCH_DESTINATION_REQUIRED(기준 여행지 선택 필요), TRAVEL_STYLE_REQUIRED(STYLE 정렬에 4문항 응답 필요) */
        CompanionCandidateSearchUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_CANDIDATE_UNAVAILABLE. 현재 두 모집 간에 동행 요청을 보낼 수 없음 */
        CompanionCandidateUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_REQUEST_ALREADY_ANSWERED. 기존 응답과 다른 결정으로 변경할 수 없음 */
        CompanionRequestAlreadyAnswered: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: COMPANION_REQUEST_NOT_FOUND. 요청이 없거나 당사자가 아님 */
        CompanionRequestNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_CLOSED. 종료된 등록으로 후보를 조회할 수 없음 */
        CompanionSearchClosed: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_EXPIRED(여행 기간 만료), COMPANION_SEARCH_LIMIT_EXCEEDED(활성 모집 최대 3개 초과), TRAVEL_STYLE_REQUIRED(모집에 저장할 여행 스타일 4문항 응답 필요) */
        CompanionSearchCreateConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_DESTINATION_REQUIRED. 재개할 등록에 기준 여행지가 없음 */
        CompanionSearchDestinationRequired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_LIMIT_EXCEEDED. 활성 모집은 최대 3개. 기존 모집 종료 후 등록·재개 가능 */
        CompanionSearchLimitExceeded: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_NOT_ENDED. 종료 또는 만료된 모집만 삭제할 수 있음 */
        CompanionSearchNotEnded: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: COMPANION_SEARCH_NOT_FOUND. 등록이 없거나 다른 회원의 등록 */
        CompanionSearchNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_EXPIRED(여행 기간 만료), COMPANION_SEARCH_DESTINATION_REQUIRED(재개할 등록에 여행지가 없음), COMPANION_SEARCH_CONFIRMED(동행 확정된 모집은 변경 불가), COMPANION_SEARCH_LIMIT_EXCEEDED(활성 모집 최대 3개 초과), TRAVEL_STYLE_REQUIRED(모집에 저장할 여행 스타일 4문항 응답 필요) */
        CompanionSearchStatusConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: COMPANION_SEARCH_EXPIRED(여행 기간 만료), COMPANION_SEARCH_CONFIRMED(동행 확정된 모집은 수정 불가), TRAVEL_STYLE_REQUIRED(모집에 저장할 여행 스타일 4문항 응답 필요) */
        CompanionSearchUpdateConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 429: EMAIL_CODE_ATTEMPTS_EXCEEDED. 이 코드는 더 사용할 수 없으며 새 코드 발급 필요. Retry-After는 제공하지 않음 */
        EmailCodeAttemptsExceeded: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 410: EMAIL_CODE_EXPIRED. 없거나 만료된 코드. 새 코드 발급 필요 */
        EmailCodeExpired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT, EMAIL_CODE_INVALID 또는 Spring 요청 오류. 형식 오류는 수정, 코드 불일치는 남은 횟수 안에서 재입력 */
        EmailCodeInvalid: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: EMAIL_VERIFICATION_UNAVAILABLE. Redis 작업 결과가 불확실할 수 있음. 코드가 소비됐으면 새 코드 발급 필요 */
        EmailConfirmationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 502: EMAIL_DELIVERY_FAILED. 코드 무효화, 발송 제한 유지. 자동 재시도 없음 */
        EmailDeliveryFailed: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 429: EMAIL_RATE_LIMITED. Retry-After 헤더와 retryAfterSeconds 이후 재요청 */
        EmailRateLimited: {
            headers: {
                /** @description 재시도 전 대기할 초 */
                "Retry-After"?: number;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: EMAIL_REQUEST_SUPERSEDED. 만료·교체된 요청이며 최신 요청을 사용해야 함 */
        EmailRequestSuperseded: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: EMAIL_REQUEST_SUPERSEDED 또는 EMAIL_CODE_ALREADY_USED. 최신 요청 또는 이미 받은 증명을 사용 */
        EmailVerificationConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: EMAIL_DELIVERY_DISABLED, EMAIL_VERIFICATION_UNAVAILABLE 또는 AUTHENTICATION_UNAVAILABLE(발송 전 가입 여부 조회). 설정·저장소 복구 후 재요청 */
        EmailVerificationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 403: ACCESS_DENIED 또는 INVALID_CSRF_TOKEN */
        Forbidden: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 500: INTERNAL_SERVER_ERROR */
        InternalServerError: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 429: LOGIN_RATE_LIMITED. 이메일 또는 IP의 로그인 실패 제한. Retry-After와 retryAfterSeconds 이후 재요청 */
        LoginRateLimited: {
            headers: {
                /** @description 재시도 전 대기할 초 */
                "Retry-After": number;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["LoginRateLimitedProblem"];
            };
        };
        /** @description 401: INVALID_CREDENTIALS와 필수 remainingAttempts. 이메일 없음·비밀번호 불일치·탈퇴·이메일 미인증·비밀번호 미등록에 동일한 응답. 불필요한 Authorization 헤더가 있으면 필터에서 UNAUTHENTICATED로 거절되며 횟수를 제공하지 않음 */
        LoginUnauthorized: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["LoginUnauthorizedProblem"];
            };
        };
        /** @description 503: LOGIN_ATTEMPTS_UNAVAILABLE(제한 저장소) 또는 AUTHENTICATION_UNAVAILABLE(DB·토큰 저장소). 무제한 우회·자동 재시도하지 않음 */
        LoginUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 401: REFRESH_TOKEN_INVALID. 같은 이름의 Refresh 쿠키가 중복되어 폐기 대상을 선택할 수 없음. 발급 경로의 쿠키만 만료시키며 다른 경로·호스트의 중복 쿠키는 브라우저에서 정리해야 함 */
        LogoutCookieInvalid: {
            headers: {
                /** @description sayroam_refresh 만료. 발급과 같은 경로·속성으로 Max-Age=0 */
                "Set-Cookie"?: string;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE. Redis 폐기 결과를 확인할 수 없음. 성공 응답·Refresh 쿠키 삭제 없이 실패하며 같은 쿠키로 재시도 가능. 폐기는 이미 실행됐을 수도 있음 */
        LogoutUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: NOTIFICATION_DELETED. 삭제한 알림은 읽음 상태를 변경할 수 없음 */
        NotificationDeleted: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: NOTIFICATION_NOT_FOUND. 없는 알림이거나 다른 회원의 알림. 둘을 구분하지 않음 */
        NotificationNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT, PASSWORD_POLICY_VIOLATION, ACCOUNT_PROOF_INVALID 또는 Spring 요청 오류. PASSWORD_CHANGE 증명과 8~24자·대문자·숫자·특수문자를 포함하고 공백·제어·숨김 문자가 없는 새 비밀번호 필요. 비밀번호 정책 실패는 증명을 소비하지 않음 */
        PasswordChangeBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: ACCOUNT_PROOF_ALREADY_USED 또는 PASSWORD_CHANGE_CONFLICT. 소비된 증명 복원 없음. 회원 상태·이메일·인증 버전 충돌 시 재로그인 후 새 본인 확인 필요 */
        PasswordChangeConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 403: ACCESS_DENIED, INVALID_CSRF_TOKEN, ACCOUNT_VERIFICATION_NOT_ALLOWED 또는 PASSWORD_CHANGE_NOT_ALLOWED. 활성·이메일 인증·기존 비밀번호 등록 계정만 허용. 소셜 전용 계정의 비밀번호 등록은 지원하지 않음 */
        PasswordChangeForbidden: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE(사전 DB 조회), EMAIL_VERIFICATION_UNAVAILABLE(증명 소비 결과 불확실) 또는 PASSWORD_CHANGE_UNAVAILABLE(DB 변경·커밋 결과 불확실). 자동 재시도 금지. 마지막 코드일 때만 Refresh 쿠키를 만료시키며 프론트는 로그인 상태를 지우고 재로그인으로 결과 확인 */
        PasswordChangeUnavailable: {
            headers: {
                /** @description PASSWORD_CHANGE_UNAVAILABLE일 때 sayroam_refresh 만료. 나머지 503에서는 설정하지 않음 */
                "Set-Cookie"?: string;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT, PASSWORD_POLICY_VIOLATION, PASSWORD_RESET_PROOF_INVALID 또는 Spring 요청 오류. 입력·비밀번호 정책 오류는 증명을 소비하지 않음. 증명 오류·재설정 불가 계정은 원래 로그인 방식 또는 새 코드 사용 */
        PasswordResetBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: PASSWORD_RESET_PROOF_ALREADY_USED 또는 PASSWORD_RESET_CONFLICT. 증명 재사용·회원 상태 변경. 자동 재전송하지 말고 로그인으로 결과 확인 후 필요한 경우 새 코드 요청 */
        PasswordResetConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 410: PASSWORD_RESET_PROOF_EXPIRED. 재설정 증명 없음·만료. 새 코드 요청 */
        PasswordResetProofExpired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE(사전 조회), EMAIL_VERIFICATION_UNAVAILABLE(증명 소비 불확실), PASSWORD_RESET_UNAVAILABLE(DB 변경·커밋 불확실). 증명 복원·자동 재전송 없음. 마지막 코드일 때 Refresh 쿠키를 만료하고 로그인 상태 정리 후 새 비밀번호 로그인으로 결과 확인 */
        PasswordResetUnavailable: {
            headers: {
                /** @description PASSWORD_RESET_UNAVAILABLE일 때만 sayroam_refresh 만료 */
                "Set-Cookie"?: string;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: AUTHENTICATION_UNAVAILABLE, EMAIL_DELIVERY_DISABLED 또는 EMAIL_VERIFICATION_UNAVAILABLE. DB·메일 비활성화·Redis 장애. 소비 결과가 불확실하면 자동 재시도 없이 새 코드 요청 */
        PasswordResetVerificationUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT(검색어 누락·100자 초과, 지도 중심의 위도·경도 누락·범위 초과·소수 20자리 초과, errors 포함) 또는 Spring 요청 오류 */
        PlaceSearchBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 401: REFRESH_TOKEN_INVALID 또는 REFRESH_TOKEN_REUSED. 쿠키 누락·중복·형식 오류·만료·폐기·회원 삭제/탈퇴·교체 한도, 또는 사용한 토큰 재사용. Refresh 쿠키를 만료시키며 재로그인 필요. 재사용은 해당 로그인만 갱신 불가로 만듦 */
        RefreshUnauthorized: {
            headers: {
                /** @description sayroam_refresh=; Path=/api/auth; Max-Age=0; HttpOnly; SameSite=Strict. Secure 설정은 발급과 동일 */
                "Set-Cookie"?: string;
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 403: ROOM_ACCESS_DENIED. 없는 방이거나 현재 참여 중인 멤버가 아님 */
        RoomAccessDenied: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: ROOM_CLOSED. 종료된 방에는 새 메시지를 보낼 수 없음 */
        RoomClosed: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT, PASSWORD_POLICY_VIOLATION, SIGNUP_PROOF_INVALID 또는 Spring 요청 오류. 입력·비밀번호 정책 검증 실패는 증명을 소비하지 않음 */
        SignupBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: SIGNUP_PROOF_ALREADY_USED 또는 EMAIL_ALREADY_REGISTERED. 이미 소비한 증명은 복구하지 않음 */
        SignupConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: EMAIL_ALREADY_REGISTERED이면 메일을 보내지 않음. 로그인·비밀번호 재설정 이용. EMAIL_REQUEST_SUPERSEDED이면 최신 발급 요청 사용 */
        SignupEmailConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 410: SIGNUP_PROOF_EXPIRED. 없거나 만료된 증명. 새 이메일 인증 필요 */
        SignupProofExpired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: EMAIL_VERIFICATION_UNAVAILABLE 또는 SIGNUP_UNAVAILABLE. 증명 소비·DB 커밋 결과가 불확실할 수 있음. 자동 재시도 없이 새 인증 필요; 계정은 이미 생성됐을 수도 있음 */
        SignupUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: SOCIAL_PROVIDER_DISABLED, SOCIAL_AUTH_INVALID, SOCIAL_AUTH_CANCELLED, SOCIAL_RETURN_PATH_INVALID, SOCIAL_SIGNUP_INVALID, SOCIAL_EMAIL_REQUIRED 또는 INVALID_INPUT. 만료·소비된 상태나 잘못된 브라우저이면 소셜 인증부터 다시 시작 */
        SocialBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: EMAIL_ALREADY_REGISTERED 또는 SOCIAL_ACCOUNT_CONFLICT. 검증된 동일 이메일의 활성 회원은 자동 연결·로그인. 비활성 회원·이미 다른 소셜 ID가 연결된 공급자 등의 충돌은 거절 */
        SocialConflict: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 401: SOCIAL_AUTH_FAILED 또는 AUTHENTICATION_REVOKED. 공급자 인증 실패·기존 로그인 수단/인증 버전 변경. 새 소셜 인증 필요 */
        SocialUnauthorized: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 503: SOCIAL_AUTH_UNAVAILABLE, AUTHENTICATION_UNAVAILABLE 또는 EMAIL_VERIFICATION_UNAVAILABLE. 상태·증명 소비나 가입 커밋 결과가 불확실할 수 있음. 자동 재시도 없이 소셜 인증부터 다시 시작 */
        SocialUnavailable: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 409: TRAVEL_STYLE_REQUIRED. 모집 수정에서 여행 스타일 4문항을 저장한 뒤 다시 요청. 등록 전 조회는 4문항 점수를 전달 */
        TravelStyleRequired: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT(여행지·시작일·종료일 누락, errors 포함), TRIP_DESTINATION_UNAVAILABLE(목록에 없거나 비활성인 여행지), TRAVEL_PERIOD_END_BEFORE_START(종료일이 시작일보다 앞섬), TRIP_TITLE_TOO_LONG(여행 이름 30자 초과) 또는 Spring 요청 오류(날짜 형식 오류). 날짜는 yyyy-MM-dd */
        TripBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT(이름 누락·100자 초과, 위도·경도 누락 또는 범위 초과, 1보다 작은 일차, 255자 초과 메모, errors 포함), TRIP_DAY_OUT_OF_RANGE(여행 기간을 벗어난 일차) 또는 Spring 요청 오류 */
        TripCustomPlaceBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: TRIP_INVITATION_NOT_FOUND. 없거나 만료된 초대 코드. 둘을 구분하지 않음 */
        TripInvitationNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: TRIP_NOT_FOUND. 없는 여행이거나 접근할 수 없는 여행. 둘을 구분하지 않음 */
        TripNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: TRIP_PLACE_NOT_FOUND. 없거나 이미 삭제된 여행 장소, 접근할 수 없는 여행의 장소. 서로 구분하지 않음 */
        TripPlaceAccessNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT(장소 ID 누락, TOUR·STORE가 아닌 출처, 1보다 작은 일차, 255자 초과 메모, errors 포함), TRIP_DAY_OUT_OF_RANGE(여행 기간을 벗어난 일차) 또는 Spring 요청 오류 */
        TripPlaceBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 404: TRIP_NOT_FOUND(없는 여행이거나 장소를 추가할 수 없는 여행. 둘을 구분하지 않음) 또는 PLACE_NOT_FOUND(저장된 장소에 없는 출처와 장소 ID) */
        TripPlaceNotFound: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: INVALID_INPUT(순서 누락, 1보다 작은 일차 또는 순서, errors 포함), TRIP_DAY_OUT_OF_RANGE(여행 기간을 벗어난 일차) 또는 BAD_REQUEST(일차 누락 등 읽을 수 없는 본문) */
        TripPlacePositionBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: TRIP_TITLE_TOO_LONG(여행 이름 30자 초과) 또는 Spring 요청 오류 */
        TripUpdateBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 401: UNAUTHENTICATED. 토큰 누락·만료·변조·잘못된 발급자/대상·유형·인증 버전 또는 탈퇴·삭제 회원. WWW-Authenticate: Bearer */
        Unauthorized: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
        /** @description 400: USER_NICKNAME_REQUIRED, USER_NICKNAME_TOO_LONG, USER_NICKNAME_INVALID, USER_PROFILE_IMAGE_URL_TOO_LONG, USER_PROFILE_IMAGE_URL_INVALID, USER_PROFILE_IMAGE_INVALID, USER_BIRTH_YEAR_INVALID, USER_BIRTH_DATE_INVALID 또는 Spring 요청 오류. 허용 필드는 nickname·profileImageUrl·gender·birthYear·birthDate이며 보호 필드와 잘못된 JSON 타입은 거절 */
        UserProfileBadRequest: {
            headers: {
                [name: string]: unknown;
            };
            content: {
                "application/problem+json": components["schemas"]["ApiProblem"];
            };
        };
    };
    parameters: never;
    requestBodies: never;
    headers: never;
    pathItems: never;
}
export type $defs = Record<string, never>;
export interface operations {
    delete: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AccountDeletionRequest"];
            };
        };
        responses: {
            /** @description 탈퇴 및 계정 정리 완료. Cache-Control: no-store. 본문·새 토큰 없음 */
            204: {
                headers: {
                    /** @description 발급과 같은 속성으로 sayroam_refresh 만료. XSRF-TOKEN은 유지 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["AccountDeletionBadRequest"];
            401: components["responses"]["AccountAuthenticationRevoked"];
            403: components["responses"]["AccountVerificationForbidden"];
            409: components["responses"]["AccountDeletionConflict"];
            410: components["responses"]["AccountProofExpired"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AccountDeletionUnavailable"];
        };
    };
    request_1: {
        parameters: {
            query?: never;
            header?: {
                /**
                 * @description 인증 메일 언어. ko/en을 지역 태그와 q 우선순위로 선택하며 누락·미지원·잘못된 값은 한국어로 처리합니다.
                 * @example en-US,en;q=0.9,ko;q=0.8
                 */
                "Accept-Language"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AccountVerificationRequest"];
            };
        };
        responses: {
            /** @description SMTP 서버에 발송 요청 완료. 수신함 도착을 보장하지 않음. Cache-Control: no-store */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["AccountVerificationResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["AccountAuthenticationRevoked"];
            403: components["responses"]["AccountVerificationForbidden"];
            409: components["responses"]["EmailRequestSuperseded"];
            429: components["responses"]["EmailRateLimited"];
            500: components["responses"]["InternalServerError"];
            502: components["responses"]["EmailDeliveryFailed"];
            503: components["responses"]["AccountVerificationUnavailable"];
        };
    };
    confirm_1: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AccountVerificationConfirmRequest"];
            };
        };
        responses: {
            /** @description 목적별 일회성 accountProof. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["AccountVerificationConfirmResponse"];
                };
            };
            400: components["responses"]["EmailCodeInvalid"];
            401: components["responses"]["AccountAuthenticationRevoked"];
            403: components["responses"]["AccountVerificationForbidden"];
            409: components["responses"]["EmailVerificationConflict"];
            410: components["responses"]["EmailCodeExpired"];
            429: components["responses"]["EmailCodeAttemptsExceeded"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AccountConfirmationUnavailable"];
        };
    };
    csrf: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description CSRF 쿠키 준비 완료 (Cache-Control: no-store) */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    request: {
        parameters: {
            query?: never;
            header?: {
                /**
                 * @description 인증 메일 언어. ko/en을 지역 태그와 q 우선순위로 선택하며 누락·미지원·잘못된 값은 한국어로 처리합니다.
                 * @example en-US,en;q=0.9,ko;q=0.8
                 */
                "Accept-Language"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailRequest"];
            };
        };
        responses: {
            /** @description SMTP 서버에 발송 요청 완료. 수신함 도착을 보장하지 않음 */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["IssuedRequest"];
                };
            };
            400: components["responses"]["BadRequest"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SignupEmailConflict"];
            429: components["responses"]["EmailRateLimited"];
            500: components["responses"]["InternalServerError"];
            502: components["responses"]["EmailDeliveryFailed"];
            503: components["responses"]["EmailVerificationUnavailable"];
        };
    };
    confirm: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailVerificationConfirmRequest"];
            };
        };
        responses: {
            /** @description 이메일에 바인딩된 가입용 증명 발급. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["EmailVerificationConfirmResponse"];
                };
            };
            400: components["responses"]["EmailCodeInvalid"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["EmailVerificationConflict"];
            410: components["responses"]["EmailCodeExpired"];
            429: components["responses"]["EmailCodeAttemptsExceeded"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["EmailConfirmationUnavailable"];
        };
    };
    login: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["LoginRequest"];
            };
        };
        responses: {
            /** @description Access Token과 Refresh 쿠키 발급. Cache-Control: no-store */
            200: {
                headers: {
                    /** @description sayroam_refresh: HttpOnly, SameSite=Strict, Path=/api/auth, 기본 Secure. local 프로필의 HTTP 개발 환경에서만 Secure 비활성화 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["LoginResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["LoginUnauthorized"];
            403: components["responses"]["Forbidden"];
            429: components["responses"]["LoginRateLimited"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["LoginUnavailable"];
        };
    };
    logout: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: {
                /** @description 브라우저가 자동 전송하는 HttpOnly 쿠키. 없는 경우에도 CSRF 검증 후 204로 브라우저 정리 */
                sayroam_refresh?: string;
            };
        };
        requestBody?: never;
        responses: {
            /** @description 현재 로그인의 후속 갱신 차단 및 Refresh 쿠키 만료. 본문 없음. 쿠키가 없거나 유효하지 않으면 브라우저 정리만 수행. Cache-Control: no-store */
            204: {
                headers: {
                    /** @description sayroam_refresh=; Path=/api/auth; Max-Age=0; HttpOnly; SameSite=Strict. 발급과 같은 Secure 설정 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["LogoutCookieInvalid"];
            403: components["responses"]["Forbidden"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["LogoutUnavailable"];
        };
    };
    change: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PasswordChangeRequest"];
            };
        };
        responses: {
            /** @description 비밀번호 변경과 기존 로그인 무효화 완료. Cache-Control: no-store. 재로그인 필요 */
            204: {
                headers: {
                    /** @description 발급과 동일한 속성으로 sayroam_refresh 만료. XSRF-TOKEN은 유지 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["PasswordChangeBadRequest"];
            401: components["responses"]["AccountAuthenticationRevoked"];
            403: components["responses"]["PasswordChangeForbidden"];
            409: components["responses"]["PasswordChangeConflict"];
            410: components["responses"]["AccountProofExpired"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["PasswordChangeUnavailable"];
        };
    };
    resetPassword: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["PasswordResetRequest"];
            };
        };
        responses: {
            /** @description 재설정 완료. Cache-Control: no-store. 새 비밀번호로 재로그인 필요 */
            204: {
                headers: {
                    /** @description 현재 브라우저의 sayroam_refresh 쿠키 만료 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["PasswordResetBadRequest"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["PasswordResetConflict"];
            410: components["responses"]["PasswordResetProofExpired"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["PasswordResetUnavailable"];
        };
    };
    requestPasswordReset: {
        parameters: {
            query?: never;
            header?: {
                /**
                 * @description 인증 메일 언어. ko/en을 지역 태그와 q 우선순위로 선택하며 누락·미지원·잘못된 값은 한국어로 처리합니다.
                 * @example en-US,en;q=0.9,ko;q=0.8
                 */
                "Accept-Language"?: string;
            };
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailRequest"];
            };
        };
        responses: {
            /** @description 안내 메일 발송 요청 완료. 가입 여부·소셜 전용 여부·메일 도착은 보장하지 않음. Cache-Control: no-store */
            202: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["IssuedRequest"];
                };
            };
            400: components["responses"]["BadRequest"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["EmailRequestSuperseded"];
            429: components["responses"]["EmailRateLimited"];
            500: components["responses"]["InternalServerError"];
            502: components["responses"]["EmailDeliveryFailed"];
            503: components["responses"]["PasswordResetVerificationUnavailable"];
        };
    };
    confirmPasswordReset: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["EmailVerificationConfirmRequest"];
            };
        };
        responses: {
            /** @description 재설정 전용 증명 발급. 비밀번호 로그인 계정의 재설정에만 사용 가능. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["PasswordResetConfirmResponse"];
                };
            };
            400: components["responses"]["EmailCodeInvalid"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["EmailVerificationConflict"];
            410: components["responses"]["EmailCodeExpired"];
            429: components["responses"]["EmailCodeAttemptsExceeded"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["PasswordResetVerificationUnavailable"];
        };
    };
    refresh: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 새 Access Token과 교체된 Refresh 쿠키. Cache-Control: no-store */
            200: {
                headers: {
                    /** @description sayroam_refresh 교체. 영속 쿠키는 남은 절대 유효기간만 Max-Age로 지정, 세션 쿠키는 Max-Age 생략 */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["LoginResponse"];
                };
            };
            401: components["responses"]["RefreshUnauthorized"];
            403: components["responses"]["Forbidden"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    signup: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SignupRequest"];
            };
        };
        responses: {
            /** @description 회원 생성 및 DB 커밋 완료. Cache-Control: no-store */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["SignupResponse"];
                };
            };
            400: components["responses"]["SignupBadRequest"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SignupConflict"];
            410: components["responses"]["SignupProofExpired"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SignupUnavailable"];
        };
    };
    startSocialLogin: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SocialAuthStartRequest"];
            };
        };
        responses: {
            /** @description 인증 주소와 유효기간. Cache-Control: no-store */
            200: {
                headers: {
                    /** @description __Host-sayroam_oauth: HttpOnly, Secure, SameSite=Lax, Path=/. HTTP local에서는 sayroam_oauth이며 Secure=false */
                    "Set-Cookie"?: string;
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["SocialAuthStartResponse"];
                };
            };
            400: components["responses"]["SocialBadRequest"];
            401: components["responses"]["SocialUnauthorized"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SocialConflict"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SocialUnavailable"];
        };
    };
    socialLoginCallback: {
        parameters: {
            query?: {
                code?: string;
                error?: string;
                state?: string;
            };
            header?: never;
            path: {
                provider: string;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 허용한 화면으로 이동. URL에 Access/Refresh Token 없음 */
            302: {
                headers: {
                    Location?: string;
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["SocialBadRequest"];
            401: components["responses"]["SocialUnauthorized"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SocialConflict"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SocialUnavailable"];
        };
    };
    listSocialProviders: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 활성 공급자 목록. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["SocialProvidersResponse"];
                };
            };
            400: components["responses"]["SocialBadRequest"];
            401: components["responses"]["SocialUnauthorized"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SocialConflict"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SocialUnavailable"];
        };
    };
    exchangeSocialLoginResult: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SocialResultExchangeRequest"];
            };
        };
        responses: {
            /** @description 로그인 또는 가입 대기. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["SocialExchangeResponse"];
                };
            };
            400: components["responses"]["SocialBadRequest"];
            401: components["responses"]["SocialUnauthorized"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SocialConflict"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SocialUnavailable"];
        };
    };
    completeSocialSignup: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SocialSignupRequest"];
            };
        };
        responses: {
            /** @description 가입 커밋 후 Access 본문과 Refresh 쿠키 발급. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["LoginResponse"];
                };
            };
            400: components["responses"]["SocialBadRequest"];
            401: components["responses"]["SocialUnauthorized"];
            403: components["responses"]["Forbidden"];
            409: components["responses"]["SocialConflict"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["SocialUnavailable"];
        };
    };
    previewCompanionCandidates: {
        parameters: {
            query: {
                dailyPace?: number;
                destinationId: number;
                endDate: string;
                /** @description 0부터 시작하는 페이지 */
                page?: number;
                /** @description 등록 전 4문항 점수. 하나라도 전달하면 네 점수 모두 필요하며 프로필 대신 사용 */
                planning?: number;
                preferredGender?: "MALE" | "FEMALE";
                preferredMaxAge?: number;
                preferredMinAge?: number;
                /** @description 등록 제목에 포함된 검색어. 앞뒤 공백은 제외 */
                q?: string;
                /** @description 페이지당 후보 수 */
                size?: number;
                /** @description OVERLAP는 겹치는 일수순, STYLE은 여행 스타일 점수순. STYLE은 4문항 응답 필수 */
                sort?: "OVERLAP" | "STYLE";
                spending?: number;
                startDate: string;
                timeTogether?: number;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 후보 목록. 조건에 맞는 후보가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionCandidateListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            409: components["responses"]["TravelStyleRequired"];
        };
    };
    getCompanionRequest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                requestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 처리 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionRequestResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionRequestNotFound"];
        };
    };
    respondToCompanionRequest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                requestId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RespondCompanionRequest"];
            };
        };
        responses: {
            /** @description 처리 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionRequestResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            404: components["responses"]["CompanionRequestNotFound"];
            409: components["responses"]["CompanionRequestAlreadyAnswered"];
        };
    };
    cancelCompanionMatch: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                requestId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 취소된 요청(CANCELLED). 이미 취소된 경우에도 현재 요청을 반환 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionRequestResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionRequestNotFound"];
            409: components["responses"]["CompanionCancellationConflict"];
        };
    };
    createCompanionSearch: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveCompanionSearchRequest"];
            };
        };
        responses: {
            /** @description 등록 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionSearchResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            409: components["responses"]["CompanionSearchCreateConflict"];
        };
    };
    updateCompanionSearch: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveCompanionSearchRequest"];
            };
        };
        responses: {
            /** @description 수정 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionSearchResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
            409: components["responses"]["CompanionSearchUpdateConflict"];
        };
    };
    deleteCompanionSearch: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 삭제 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
            409: components["responses"]["CompanionSearchNotEnded"];
        };
    };
    closeCompanionSearch: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ChangeCompanionSearchStatusRequest"];
            };
        };
        responses: {
            /** @description 상태 변경 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionSearchResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
            409: components["responses"]["CompanionSearchStatusConflict"];
        };
    };
    listCompanionCandidates: {
        parameters: {
            query?: {
                /** @description 0부터 시작하는 페이지 */
                page?: number;
                /** @description 등록 제목에 포함된 검색어. 앞뒤 공백은 제외 */
                q?: string;
                /** @description 페이지당 후보 수 */
                size?: number;
                /** @description OVERLAP는 겹치는 일수순, STYLE은 여행 스타일 점수순. STYLE은 4문항 응답 필수 */
                sort?: "OVERLAP" | "STYLE";
            };
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 후보 목록. 조건에 맞는 후보가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionCandidateListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
            409: components["responses"]["CompanionCandidateSearchUnavailable"];
        };
    };
    getCompanionMatchingStatus: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 조건 버전과 탐색 상태 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionMatchingStatusResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
        };
    };
    listCompanionRequests: {
        parameters: {
            query?: {
                status?: "PENDING" | "ACCEPTED" | "REJECTED" | "EXPIRED" | "CANCELLED";
            };
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 처리 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionRequestResponse"][];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
        };
    };
    sendCompanionRequest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                searchId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SendCompanionRequest"];
            };
        };
        responses: {
            /** @description 처리 결과 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionRequestResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["CompanionSearchNotFound"];
            409: components["responses"]["CompanionCandidateUnavailable"];
        };
    };
    listMyCompanionSearches: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 본인 등록 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CompanionSearchListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    listDestinations: {
        parameters: {
            query?: {
                /**
                 * @description 여행지 이름
                 * @example 고성
                 */
                q?: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행지 목록. 검색 결과가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["DestinationListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    listMyNotifications: {
        parameters: {
            query?: {
                /** @description 이 ID보다 작은 알림 조회. 첫 조회는 생략 */
                beforeId?: number;
                /** @description 조회할 최대 알림 개수 */
                size?: number;
                /** @description true이면 읽지 않은 알림만 조회 */
                unreadOnly?: boolean;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 알림 목록 조회 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["NotificationListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    readAllMyNotifications: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReadAllNotificationsRequest"];
            };
        };
        responses: {
            /** @description 전체 읽음 처리 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    deleteNotification: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 알림 ID */
                notificationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 알림 삭제 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["NotificationNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    updateNotificationReadStatus: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 알림 ID */
                notificationId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateNotificationReadRequest"];
            };
        };
        responses: {
            /** @description 읽음 상태 변경 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["NotificationNotFound"];
            409: components["responses"]["NotificationDeleted"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    getMyNotificationSummary: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 알림 개수 요약 조회 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["NotificationSummaryResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    searchPlaces: {
        parameters: {
            query: {
                /**
                 * @description 지도 중심의 위도(WGS84)
                 * @example 35.1587
                 */
                latitude: number;
                /**
                 * @description 지도 중심의 경도(WGS84)
                 * @example 129.1604
                 */
                longitude: number;
                /**
                 * @description 검색어. 앞뒤 공백 제거 후 1~100자
                 * @example 해운대
                 */
                query: string;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 검색 결과. 결과가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["PlaceSearchResponse"];
                };
            };
            400: components["responses"]["PlaceSearchBadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    getRecruitmentApplication: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 참여 신청 ID */
                applicationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 신청 상세 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            /** @description 참여 신청 없음 또는 조회 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
        };
    };
    withdrawRecruitmentApplication: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 참여 신청 ID */
                applicationId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 철회한 신청 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            /** @description 참여 신청 없음 또는 조회 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            /** @description 대기 중인 신청이 아님 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
        };
    };
    respondToRecruitmentApplication: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 참여 신청 ID */
                applicationId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["RespondRecruitmentApplicationRequest"];
            };
        };
        responses: {
            /** @description 처리된 신청 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 참여 신청 없음 또는 조회 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            /** @description 이미 처리된 신청 또는 모집 상태나 정원에 따른 제한 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
        };
    };
    listMyRecruitmentApplications: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 보낸 신청 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"][];
                };
            };
            401: components["responses"]["Unauthorized"];
        };
    };
    getRecruitmentChat: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집 채팅방 ID */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 모집글과 신청 정보 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집 채팅방 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
        };
    };
    removeRecruitmentChatGuest: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집 채팅방 ID */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 채팅방에서 내보내기 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집 채팅방 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    listRecruitments: {
        parameters: {
            query?: {
                destinationId?: number | null;
                endDate?: string | null;
                keyword?: string | null;
                /** @description 0부터 시작하는 페이지 */
                page?: number | null;
                /** @description 페이지당 모집글 수 */
                size?: number | null;
                startDate?: string | null;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 모집글 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
        };
    };
    createRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveRecruitmentRequest"];
            };
        };
        responses: {
            /** @description 작성된 모집글 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
        };
    };
    getRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 모집글 상세 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
        };
    };
    updateRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["SaveRecruitmentRequest"];
            };
        };
        responses: {
            /** @description 수정된 모집글 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            /** @description 모집글 없음 또는 관리 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
            /** @description 멤버가 있거나 확정되어 변경할 수 없는 조건 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentDetailResponse"];
                };
            };
        };
    };
    deleteRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 삭제 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            /** @description 모집글 없음 또는 관리 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 삭제할 수 없는 모집 상태 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    listReceivedRecruitmentApplications: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 받은 신청 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"][];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"][];
                };
            };
        };
    };
    applyForRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 신청 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            /** @description 해당 모집글의 채팅방에 참여 중인 문의자가 아니거나 모집에서 내보낸 회원 */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
            /** @description 중복 신청 또는 신청할 수 없는 상태 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentApplicationResponse"];
                };
            };
        };
    };
    openRecruitmentChat: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 신규 또는 기존 대화방 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            /** @description 나이·성별 조건 불일치 또는 대화 권한 없음 */
            403: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
            /** @description 대화를 시작할 수 없는 모집 상태 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentChatResponse"];
                };
            };
        };
    };
    listRecruitmentMemberProfiles: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 공개 프로필 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentProfileResponse"][];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentProfileResponse"][];
                };
            };
        };
    };
    listRecruitmentMembers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 관리용 멤버 명단 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentMemberListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentMemberListResponse"];
                };
            };
        };
    };
    removeRecruitmentMember: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 내보낼 멤버의 회원 ID */
                memberUserId: number;
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 멤버 내보내기 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집글 또는 멤버 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 여행 확정 후에는 멤버 변경 불가 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    leaveRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 참여 취소 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["Forbidden"];
            /** @description 모집글 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            /** @description 확정 후에는 여행에서 나가야 함 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
        };
    };
    confirmRecruitment: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /** @description 모집글 ID */
                recruitmentId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 생성된 여행 ID */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ConfirmRecruitmentResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            /** @description 모집글 없음 또는 관리 권한 없음 */
            404: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ConfirmRecruitmentResponse"];
                };
            };
            /** @description 멤버가 없거나 확정할 수 없는 모집 상태 */
            409: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ConfirmRecruitmentResponse"];
                };
            };
        };
    };
    listJoinedRecruitments: {
        parameters: {
            query?: {
                destinationId?: number | null;
                endDate?: string | null;
                keyword?: string | null;
                /** @description 0부터 시작하는 페이지 */
                page?: number | null;
                /** @description 페이지당 모집글 수 */
                size?: number | null;
                startDate?: string | null;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 참여한 모집글 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
        };
    };
    listMyRecruitments: {
        parameters: {
            query?: {
                destinationId?: number | null;
                endDate?: string | null;
                keyword?: string | null;
                /** @description 0부터 시작하는 페이지 */
                page?: number | null;
                /** @description 페이지당 모집글 수 */
                size?: number | null;
                startDate?: string | null;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 내 모집글 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
        };
    };
    listRecommendedRecruitments: {
        parameters: {
            query?: {
                destinationId?: number | null;
                endDate?: string | null;
                keyword?: string | null;
                /** @description 0부터 시작하는 페이지 */
                page?: number | null;
                /** @description 페이지당 모집글 수 */
                size?: number | null;
                startDate?: string | null;
            };
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 추천 모집글 목록 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RecruitmentListResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
        };
    };
    listMyRooms: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 참여 중인 방이 없으면 rooms는 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RoomListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    findMembers: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 조회 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["RoomMemberListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    leave: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 나가기 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    findAfter: {
        parameters: {
            query?: {
                /** @description 마지막으로 받은 메시지 ID. 생략하면 처음부터 조회 */
                afterId?: number;
                /** @description 한 번에 조회할 최대 개수 */
                size?: number;
            };
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 조회 성공. 메시지가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ChatMessageResponse"][];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    sendChatMessage: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ChatMessageRequest"];
            };
        };
        responses: {
            /** @description 저장 성공 또는 이미 저장된 메시지 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ChatMessageResponse"];
                };
            };
            400: components["responses"]["ChatMessageBadRequest"];
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            409: components["responses"]["RoomClosed"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    getChatMessageSummary: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 조회 성공 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["ChatMessageSummaryResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    advanceLastRead: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 방 ID
                 * @example 7
                 */
                roomId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["ReadPositionRequest"];
            };
        };
        responses: {
            /** @description 기록 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            403: components["responses"]["RoomAccessDenied"];
            404: components["responses"]["ChatMessageNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    joinTrip: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["JoinTripRequest"];
            };
        };
        responses: {
            /** @description 참여·재참여 완료 또는 이미 참여 중 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["JoinTripResponse"];
                };
            };
            /** @description INVALID_INPUT. 초대 코드 누락 */
            400: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/problem+json": components["schemas"]["ApiProblem"];
                };
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripInvitationNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    deleteTripPlace: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 장소 ID
                 * @example 31
                 */
                tripPlaceId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행 장소 삭제 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripPlaceAccessNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    moveTripPlace: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 장소 ID
                 * @example 31
                 */
                tripPlaceId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["MoveTripPlaceRequest"];
            };
        };
        responses: {
            /** @description 일차와 순서 변경 완료 */
            204: {
                headers: {
                    [name: string]: unknown;
                };
                content?: never;
            };
            400: components["responses"]["TripPlacePositionBadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripPlaceAccessNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    listMyTrips: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행 목록. 볼 수 있는 여행이 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TripListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    createTrip: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["CreateTripRequest"];
            };
        };
        responses: {
            /** @description 여행 생성 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CreateTripResponse"];
                };
            };
            400: components["responses"]["TripBadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    getTrip: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행 조회 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TripSummaryResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    updateTrip: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateTripRequest"];
            };
        };
        responses: {
            /** @description 여행 수정 완료. 여행 ID와 저장된 이름을 응답 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["UpdateTripResponse"];
                };
            };
            400: components["responses"]["TripUpdateBadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    addTripCustomPlace: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AddTripCustomPlaceRequest"];
            };
        };
        responses: {
            /** @description 여행 장소 추가 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["AddTripPlaceResponse"];
                };
            };
            400: components["responses"]["TripCustomPlaceBadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    getTripInvitation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 초대 코드 또는 null */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CurrentTripInvitationResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    issueTripInvitation: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 유효한 초대 코드 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TripInvitationResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    listTripPlaces: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행 장소 목록. 담긴 장소가 없으면 빈 배열 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TripPlaceListResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    addTripPlace: {
        parameters: {
            query?: never;
            header?: never;
            path: {
                /**
                 * @description 여행 ID
                 * @example 12
                 */
                tripId: number;
            };
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["AddTripPlaceRequest"];
            };
        };
        responses: {
            /** @description 여행 장소 추가 완료 */
            201: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["AddTripPlaceResponse"];
                };
            };
            400: components["responses"]["TripPlaceBadRequest"];
            401: components["responses"]["Unauthorized"];
            404: components["responses"]["TripPlaceNotFound"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    me: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 회원 정보. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CurrentUserResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    updateProfile: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateUserProfileRequest"];
            };
        };
        responses: {
            /** @description 변경된 회원 정보. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CurrentUserResponse"];
                };
            };
            400: components["responses"]["UserProfileBadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    loginMethods: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 현재 회원의 로그인 수단. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["UserLoginMethodsResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    uploadProfileImage: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UploadProfileImageRequest"];
            };
        };
        responses: {
            /** @description 사진이 변경된 회원 정보. Cache-Control: no-store */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["CurrentUserResponse"];
                };
            };
            400: components["responses"]["UserProfileBadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
        };
    };
    getMyTravelStyle: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody?: never;
        responses: {
            /** @description 여행 스타일 조회 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TravelStyleResponse"];
                };
            };
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
    updateMyTravelStyle: {
        parameters: {
            query?: never;
            header?: never;
            path?: never;
            cookie?: never;
        };
        requestBody: {
            content: {
                "application/json": components["schemas"]["UpdateTravelStyleRequest"];
            };
        };
        responses: {
            /** @description 여행 스타일 수정 완료 */
            200: {
                headers: {
                    [name: string]: unknown;
                };
                content: {
                    "application/json": components["schemas"]["TravelStyleResponse"];
                };
            };
            400: components["responses"]["BadRequest"];
            401: components["responses"]["Unauthorized"];
            500: components["responses"]["InternalServerError"];
            503: components["responses"]["AuthenticationUnavailable"];
        };
    };
}

/** operationId별 공통 실행 정보. 브라우저 이동용 콜백은 제외합니다. 직접 수정하지 않습니다. */
export const apiRoutes = {
    addTripCustomPlace: {
        method: "post",
        path: "/api/trips/{tripId}/custom-places",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    addTripPlace: {
        method: "post",
        path: "/api/trips/{tripId}/places",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    advanceLastRead: {
        method: "patch",
        path: "/api/rooms/{roomId}/read-position",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    applyForRecruitment: {
        method: "post",
        path: "/api/recruitments/{recruitmentId}/applications",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    cancelCompanionMatch: {
        method: "post",
        path: "/api/companion-requests/{requestId}/cancel",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    change: {
        method: "patch",
        path: "/api/auth/password",
        auth: "required",
        csrf: true,
        responses: { "204": false },
    },
    closeCompanionSearch: {
        method: "patch",
        path: "/api/companion-searches/{searchId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    completeSocialSignup: {
        method: "post",
        path: "/api/auth/social/signup",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    confirm: {
        method: "post",
        path: "/api/auth/email-verifications/verify",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    confirm_1: {
        method: "post",
        path: "/api/auth/account-verifications/verify",
        auth: "required",
        csrf: true,
        responses: { "200": true },
    },
    confirmPasswordReset: {
        method: "post",
        path: "/api/auth/password-reset-verifications/verify",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    confirmRecruitment: {
        method: "post",
        path: "/api/recruitments/{recruitmentId}/trip",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    createCompanionSearch: {
        method: "post",
        path: "/api/companion-searches",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    createRecruitment: {
        method: "post",
        path: "/api/recruitments",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    createTrip: {
        method: "post",
        path: "/api/trips",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    csrf: {
        method: "get",
        path: "/api/auth/csrf",
        auth: "none",
        csrf: false,
        responses: { "204": false },
    },
    delete: {
        method: "post",
        path: "/api/auth/account-deletion",
        auth: "required",
        csrf: true,
        responses: { "204": false },
    },
    deleteCompanionSearch: {
        method: "delete",
        path: "/api/companion-searches/{searchId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    deleteNotification: {
        method: "delete",
        path: "/api/notifications/{notificationId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    deleteRecruitment: {
        method: "delete",
        path: "/api/recruitments/{recruitmentId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    deleteTripPlace: {
        method: "delete",
        path: "/api/trip-places/{tripPlaceId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    exchangeSocialLoginResult: {
        method: "post",
        path: "/api/auth/social/results/exchange",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    findAfter: {
        method: "get",
        path: "/api/rooms/{roomId}/messages",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    findMembers: {
        method: "get",
        path: "/api/rooms/{roomId}/members",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getChatMessageSummary: {
        method: "get",
        path: "/api/rooms/{roomId}/messages/summary",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getCompanionMatchingStatus: {
        method: "get",
        path: "/api/companion-searches/{searchId}/matching-status",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getCompanionRequest: {
        method: "get",
        path: "/api/companion-requests/{requestId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getMyNotificationSummary: {
        method: "get",
        path: "/api/notifications/summary",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getMyTravelStyle: {
        method: "get",
        path: "/api/users/me/travel-style",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getRecruitment: {
        method: "get",
        path: "/api/recruitments/{recruitmentId}",
        auth: "none",
        csrf: false,
        responses: { "200": true },
    },
    getRecruitmentApplication: {
        method: "get",
        path: "/api/recruitment-applications/{applicationId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getRecruitmentChat: {
        method: "get",
        path: "/api/recruitment-chats/{roomId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getTrip: {
        method: "get",
        path: "/api/trips/{tripId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    getTripInvitation: {
        method: "get",
        path: "/api/trips/{tripId}/invitation",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    issueTripInvitation: {
        method: "post",
        path: "/api/trips/{tripId}/invitation",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    joinTrip: {
        method: "post",
        path: "/api/trip-members",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    leave: {
        method: "delete",
        path: "/api/rooms/{roomId}/members/me",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    leaveRecruitment: {
        method: "delete",
        path: "/api/recruitments/{recruitmentId}/members/me",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    listCompanionCandidates: {
        method: "get",
        path: "/api/companion-searches/{searchId}/candidates",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listCompanionRequests: {
        method: "get",
        path: "/api/companion-searches/{searchId}/requests",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listDestinations: {
        method: "get",
        path: "/api/destinations",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listJoinedRecruitments: {
        method: "get",
        path: "/api/recruitments/joined",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyCompanionSearches: {
        method: "get",
        path: "/api/companion-searches/me",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyNotifications: {
        method: "get",
        path: "/api/notifications",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyRecruitmentApplications: {
        method: "get",
        path: "/api/recruitment-applications/me",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyRecruitments: {
        method: "get",
        path: "/api/recruitments/me",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyRooms: {
        method: "get",
        path: "/api/rooms",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listMyTrips: {
        method: "get",
        path: "/api/trips",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listReceivedRecruitmentApplications: {
        method: "get",
        path: "/api/recruitments/{recruitmentId}/applications",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listRecommendedRecruitments: {
        method: "get",
        path: "/api/recruitments/recommendations",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listRecruitmentMemberProfiles: {
        method: "get",
        path: "/api/recruitments/{recruitmentId}/member-profiles",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listRecruitmentMembers: {
        method: "get",
        path: "/api/recruitments/{recruitmentId}/members",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    listRecruitments: {
        method: "get",
        path: "/api/recruitments",
        auth: "none",
        csrf: false,
        responses: { "200": true },
    },
    listSocialProviders: {
        method: "get",
        path: "/api/auth/social/providers",
        auth: "none",
        csrf: false,
        responses: { "200": true },
    },
    listTripPlaces: {
        method: "get",
        path: "/api/trips/{tripId}/places",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    login: {
        method: "post",
        path: "/api/auth/login",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    loginMethods: {
        method: "get",
        path: "/api/users/me/login-methods",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    logout: {
        method: "post",
        path: "/api/auth/logout",
        auth: "none",
        csrf: true,
        responses: { "204": false },
    },
    me: {
        method: "get",
        path: "/api/users/me",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    moveTripPlace: {
        method: "patch",
        path: "/api/trip-places/{tripPlaceId}/position",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    openRecruitmentChat: {
        method: "post",
        path: "/api/recruitments/{recruitmentId}/chat",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    previewCompanionCandidates: {
        method: "get",
        path: "/api/companion-candidates",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    readAllMyNotifications: {
        method: "patch",
        path: "/api/notifications",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    refresh: {
        method: "post",
        path: "/api/auth/refresh",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    removeRecruitmentChatGuest: {
        method: "delete",
        path: "/api/recruitment-chats/{roomId}/guest",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    removeRecruitmentMember: {
        method: "delete",
        path: "/api/recruitments/{recruitmentId}/members/{memberUserId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    request: {
        method: "post",
        path: "/api/auth/email-verifications",
        auth: "none",
        csrf: true,
        responses: { "202": true },
    },
    request_1: {
        method: "post",
        path: "/api/auth/account-verifications",
        auth: "required",
        csrf: true,
        responses: { "202": true },
    },
    requestPasswordReset: {
        method: "post",
        path: "/api/auth/password-reset-verifications",
        auth: "none",
        csrf: true,
        responses: { "202": true },
    },
    resetPassword: {
        method: "post",
        path: "/api/auth/password-reset",
        auth: "none",
        csrf: true,
        responses: { "204": false },
    },
    respondToCompanionRequest: {
        method: "patch",
        path: "/api/companion-requests/{requestId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    respondToRecruitmentApplication: {
        method: "patch",
        path: "/api/recruitment-applications/{applicationId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    searchPlaces: {
        method: "get",
        path: "/api/places",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    sendChatMessage: {
        method: "post",
        path: "/api/rooms/{roomId}/messages",
        auth: "required",
        csrf: false,
        responses: { "201": true },
    },
    sendCompanionRequest: {
        method: "post",
        path: "/api/companion-searches/{searchId}/requests",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    signup: {
        method: "post",
        path: "/api/auth/signup",
        auth: "none",
        csrf: true,
        responses: { "201": true },
    },
    startSocialLogin: {
        method: "post",
        path: "/api/auth/social/{provider}/authorizations",
        auth: "none",
        csrf: true,
        responses: { "200": true },
    },
    updateCompanionSearch: {
        method: "put",
        path: "/api/companion-searches/{searchId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    updateMyTravelStyle: {
        method: "patch",
        path: "/api/users/me/travel-style",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    updateNotificationReadStatus: {
        method: "patch",
        path: "/api/notifications/{notificationId}",
        auth: "required",
        csrf: false,
        responses: { "204": false },
    },
    updateProfile: {
        method: "patch",
        path: "/api/users/me",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    updateRecruitment: {
        method: "put",
        path: "/api/recruitments/{recruitmentId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    updateTrip: {
        method: "patch",
        path: "/api/trips/{tripId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    uploadProfileImage: {
        method: "post",
        path: "/api/users/me/profile-image",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
    withdrawRecruitmentApplication: {
        method: "delete",
        path: "/api/recruitment-applications/{applicationId}",
        auth: "required",
        csrf: false,
        responses: { "200": true },
    },
} as const satisfies Record<
    Exclude<keyof operations, "socialLoginCallback">,
    {
        method: string;
        path: keyof paths;
        auth: "none" | "required";
        csrf: boolean;
        responses: Readonly<Record<string, boolean>>;
    }
>;
