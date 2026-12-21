# 백엔드 아키텍처 규약

`backend/`의 모든 도메인 패키지에 적용하는 구조 규칙입니다. 새 코드는 이 규약을 따르고, 기존 코드는 리팩터링할 때 이 규약에 맞춥니다.

도메인별 구현은 [라우터·정책 목록](../domain/README.md), 실행·환경 설정은 [개발 환경](../development/README.md)에서 확인합니다.
문서 배치와 작성 형식은 [문서 목록](../README.md)을 따릅니다.

## 목적

클린 아키텍처의 **의존성 방향과 간소화 DDD를 따르고, 포트는 효과가 큰 곳에만 둡니다.** 도메인 객체가 업무 규칙을 책임지고 서비스가 유스케이스의 흐름을 조정합니다. 유스케이스마다 in/out 포트를 모두 만드는 방식은 인터페이스와 매핑 코드가 늘어 구조 파악과 변경 비용이 커지므로 쓰지 않습니다.

> 비즈니스 로직을 기술과 전달 방식(웹, DB, 외부 API)에서 분리해, 기술이 바뀌어도 비즈니스 로직은 그대로 두고 기술 없이도 테스트할 수 있게 합니다.

의존성은 항상 비즈니스 로직(domain) 쪽으로만 향합니다. 서비스가 JPA 같은 기술을 직접 참조하지 않도록 인터페이스로 방향을 뒤집어(DIP) 기술이 비즈니스 로직에 의존하게 합니다.

이 규약이 지키려는 것은 세 가지입니다.

- 비즈니스 로직(domain, application)이 외부 기술(외부 API, MQ, 캐시 등)에 직접 의존하지 않습니다.
- JPA의 장점(변경 감지, 지연 로딩, 영속성 컨텍스트)은 그대로 활용합니다.
- 패키지 구조만 보고 코드 위치를 예측할 수 있습니다.

## 핵심 원칙

| 대상 | 규칙 |
| --- | --- |
| 의존성 방향 | 항상 안쪽(domain)을 향합니다. domain은 다른 계층을 모릅니다 |
| 도메인 규칙 | 규칙을 가진 객체에게 맡깁니다. 값을 꺼내 바깥에서 판단하지 않습니다 |
| JPA 엔티티 | 도메인 클래스에 `@Entity`를 직접 붙입니다. 도메인과 엔티티를 분리하지 않습니다 |
| DB 리포지토리 | domain에 스프링 import 없는 순수 인터페이스를 두고, infrastructure의 Spring Data 인터페이스가 다중 상속으로 구현합니다 |
| 외부 연동(결제, 외부 API, MQ, Redis, S3 등) | application에 out 포트를 두고 infrastructure에서 어댑터로 구현합니다 |
| in 포트(UseCase 인터페이스) | 만들지 않습니다. 컨트롤러가 서비스를 직접 호출합니다 |
| 복잡한 조회 | application에 조회 전용 인터페이스를 두고 infrastructure에서 구현합니다 |
| 트랜잭션 | `@Transactional`은 application 서비스 메서드에만 붙입니다 |
| Swagger | 애너테이션은 `XxxApi` 인터페이스에만 둡니다. 컨트롤러에는 두지 않습니다 |

## 패키지 구조

도메인(기능) 단위로 먼저 나누고, 그 안을 4개 계층으로 나눕니다. 계층 간 의존 방향은 아래와 같습니다.

```text
presentation ──▶ application ──▶ domain
                      ▲             ▲
                      │ out 포트 구현 │ Repository 구현
                      └── infrastructure ──┘
```

domain은 어떤 계층도 참조하지 않습니다. infrastructure는 application의 out 포트와 domain의 리포지토리 인터페이스를 구현하는 방식으로만 안쪽에 의존합니다.

도메인별 최상위 패키지(`com.daebangg.sayroam.<domain>`) 아래에 네 계층을 두고, 계층을 나눌 때는 아래 하위 패키지 이름을 사용합니다.

```text
<domain>/
  domain/          JPA 엔티티, enum, 값 객체, 리포지토리 인터페이스
    error/         ErrorCode 구현
    event/         도메인 이벤트
  application/
    service/       유스케이스 서비스
    listener/      서버 안에서 발행된 도메인 이벤트에 반응해 유스케이스를 이어가는 리스너
    dto/           서비스 입출력 객체
    port/out/      외부 의존 인터페이스
  presentation/
    controller/    REST 컨트롤러
    api/           OpenAPI 애너테이션을 분리한 인터페이스
    dto/           요청·응답 객체
    cookie/        HTTP 쿠키 발급·조회와 해당 설정
    event/         커밋된 도메인 이벤트를 클라이언트 실시간 이벤트로 내보내는 리스너
  infrastructure/
    persistence/   리포지토리·저장 포트의 구현
    messaging/     외부로 메시지를 내보내는 구현과 설정(메일 발송 등)
    identity/      외부 신원 공급자 연동과 설정
    security/      토큰 서명·비밀번호 해싱과 설정
    client/        외부 API 호출 구현과 설정(예: TourAPI 장소 검색)
```

### 하위 패키지

- 위 목록에 없는 하위 패키지를 추가하지 않습니다. 필요하면 이 문서를 먼저 수정합니다.
- `domain`은 엔티티, enum, 값 객체, 리포지토리 인터페이스를 종류별로 나누지 않고 `domain` 바로 아래에 둡니다. 함께 바뀌는 엔티티와 enum을 한 패키지에 모으고, 엔티티끼리 package-private으로 협력할 수 있게 하기 위해서입니다.
- `domain`의 하위 패키지는 다른 계층과 도메인에 공개하는 계약인 `error/`(API 응답으로 나가는 에러 코드)와 `event/`(다른 도메인이 구독하는 이벤트)만 둡니다.
- `application`, `presentation`, `infrastructure`는 계층 안의 파일이 적으면 하위 패키지 없이 계층 바로 아래에 둘 수 있습니다. 나눌 때는 위 목록의 이름을 사용합니다.
- `infrastructure`의 하위 패키지는 역할로 나누고, 구현 기술은 클래스 이름의 접두사로 드러냅니다. 예: `persistence/RedisRefreshTokenStore`, `persistence/AuthQueryRepositoryImpl`. `redis`, `jpa`, `smtp` 같은 기술 이름으로 패키지를 만들지 않습니다.
- 저장 외의 역할(메일 발송, 결제 등)을 구현할 때는 역할 이름의 하위 패키지를 위 목록에 먼저 추가합니다.
- 여러 도메인이 쓰는 값 객체는 `common/domain`, 전역 설정·예외·범용 헬퍼는 `global`에 둡니다.
- REST 외 진입점은 `presentation` 아래 역할 이름의 하위 패키지(예: `event/`, `scheduling/`)에 두고, 그 안은 종류별로 나누지 않습니다.
- 웹소켓은 서버가 클라이언트에게 이벤트를 내보내는 수신 전용 연결입니다. 클라이언트의 쓰기(메시지 전송 등)는 HTTP API로 받습니다.
- 도메인과 무관한 웹소켓 연결 기반은 계층을 나누지 않고 `global/websocket`에 둡니다. 엔드포인트·내장 브로커 설정(`WebSocketConfig`), 인증(`StompAuthInterceptor`)·경로 권한(`StompAuthorizationInterceptor`) 인터셉터, 구독 RECEIPT 보완, 연결 principal, 에러 프레임 변환, 서버 측 연결 종료(`StompSessionCloser`), 토큰 만료·로그인 무효화 시 종료, 회원별 이벤트 전송(`UserEventSender`)과 이벤트 형식(`UserEvent`, `EventType`, `EventPayload`)이 대상입니다. global은 도메인 규칙을 모르며, 받을 회원은 호출한 쪽이 정합니다.
- 커밋된 도메인 이벤트를 클라이언트 실시간 이벤트로 내보내는 리스너는 각 도메인의 `presentation/event/`에 두고, payload는 `presentation/dto/`에 둡니다(예: `ChatMessagePushListener`, `RoomMemberPushListener`). 리스너는 받을 회원을 application 서비스에 묻고 `UserEventSender`로 보내며, 업무 판단은 하지 않습니다. REST 응답과 같은 표현이면 응답 DTO를 payload로 재사용합니다. 목적지·이벤트 형식·종료 코드 계약은 [실시간 연결](../infrastructure/websocket.md)을 따릅니다.
- 서버 안에서 발행된 도메인 이벤트에 반응해 조회·판단을 거쳐 다른 서비스나 out 포트를 호출하는 리스너는 `application/listener/`에 둡니다.
- 주기 실행처럼 서비스를 시작시키는 백그라운드 진입점은 `presentation/scheduling/`에 둡니다. 이벤트·주기 실행을 함께 받아 작업을 돌리는 워커(`CompanionMatchingWorker`)도 여기에 둡니다. 작업 선점·재시도·트랜잭션은 application 서비스가 담당합니다.

### DTO 이름

- `application/dto`의 입력은 유스케이스 이름에 `Command`를 붙입니다. 예: `UpdateUserProfileCommand`. 조회 조건이면 `Query`를 붙입니다.
- `application/dto`의 출력은 담긴 내용에 `Result`를 붙입니다. 예: `UserProfileResult`. 여러 유스케이스가 같은 결과를 반환하면 하나를 함께 씁니다.
- 유스케이스 메서드의 인자가 4개 이하면 `Command`를 만들지 않고 값을 직접 받습니다. 5개 이상이거나, 입력을 묶어서 검증·변환해야 할 때만 `Command`로 묶습니다.
- `presentation/dto`의 클래스는 `XxxRequest`, `XxxResponse`로 이름 짓습니다.
- 서비스는 `Request`·`Response` 타입을 받거나 반환하지 않습니다. 컨트롤러가 `Request`를 `Command`로, `Result`를 `Response`로 변환합니다.

## 코드 작성 규칙

### Java 타입 선언

- Java 21을 사용합니다. 운영·테스트 코드 모두 `var`를 사용하지 않습니다. 지역 변수, 향상된 for문, try-with-resources도 실제 타입을 명시합니다. Lombok의 `var`·`val`로 우회하지 않습니다.
- 반환 타입과 제네릭 인자를 확인하고 `Optional<AccountCredentialsResult>`, `List<Locale.LanguageRange>`, `ResponseEntity.BodyBuilder`처럼 선언만으로 타입을 알 수 있게 작성합니다.
- 타입을 숨기기 위해 `Object`나 raw type으로 바꾸지 않습니다. 외부 API가 실제로 반환하는 `Object`, 와일드카드, 기존 라이브러리의 raw type 제약은 해당 계약에 맞게 유지합니다.
- 중첩 타입은 `AccountVerificationStore.Subject`처럼 소유 타입을 드러내는 표기를 우선합니다. 필요한 import를 추가하고 타입 이름 충돌이 없으면 선언에 전체 패키지 경로를 반복하지 않습니다.
- 타입 선언만 정리하는 작업에서는 초기화식·분기·예외·null 처리·트랜잭션·외부 계약을 함께 바꾸지 않습니다.

### 엔티티 getter

- 필드를 그대로 반환하는 getter는 직접 구현하지 않고 Lombok `@Getter`로 생성합니다.
- `@Getter`는 협력에 필요한 필드에만 붙입니다. 엔티티 클래스 전체에 붙이면 이후 추가되는 필드까지 자동으로 공개되므로 사용하지 않습니다. 엔티티에는 `@Setter`, `@Data`를 사용하지 않습니다.
- 예외로 감사 시각처럼 읽기 전용 메타데이터만 가진 클래스(`BaseTimeEntity`)는 클래스 전체에 `@Getter`를 붙일 수 있습니다.
- 값을 계산하거나 연관 객체에서 꺼내는 메서드(`RoomMember.isOwner`, `RoomInvitation.getRoomId`)는 직접 구현합니다.

### 클래스 멤버 배치

- 상수 → 필드 → 생성자·정적 팩터리 → 메서드 순으로 둡니다.
- 메서드는 접근 제한자 순서가 아니라 읽는 흐름대로 둡니다. public 메서드끼리는 기능 흐름(예: 생성 → 변경 → 조회)이나 기능별 묶음 순서로 둡니다.
- private 메서드는 처음 호출하는 메서드 바로 아래에 둡니다(내려가기 규칙). 여러 메서드가 함께 쓰는 private 메서드는 클래스 맨 아래에 모읍니다.
- 오버로드한 메서드는 사이에 다른 메서드를 두지 않고 붙여 둡니다.
- 새 메서드를 추가할 때 클래스 맨 끝에 붙이지 않고 위 기준에 맞는 위치에 넣습니다.

### API URL

- 도메인 API(room, chat, users, trip, 이후 매칭 등)는 명사형 리소스 URL만 사용하고 경로에 동사를 넣지 않습니다. 좋은 예 `DELETE /api/rooms/{roomId}/members/me`, 피할 예 `POST /api/rooms/{roomId}/leave`.
- 새로 생기는 것은 컬렉션에 `POST`, 상태 전환은 그 리소스에 `PATCH`와 `{status}`, 제거·탈퇴는 `DELETE`를 사용합니다. 좋은 예 `PATCH /api/applications/{id}` + `{status}`, 피할 예 `POST /api/applications/{id}/approve`.
- 현재 사용자의 것은 `me`로 표현하고 userId를 경로나 본문으로 받지 않습니다. 좋은 예 `PATCH /api/users/me`, 피할 예 `PATCH /api/users/{userId}`.
- Path는 대상 리소스 식별, Query는 조회 필터·정렬·페이지, Body는 생성·수정 데이터에 사용합니다. 초대 코드 같은 비밀값은 Path에 두지 않습니다. 좋은 예 `POST /api/room-members` + `{invitationCode}`, 피할 예 `POST /api/room-invitations/{code}/join`.
- 중첩은 한 단계로 얕게 유지합니다. 컬렉션은 클라이언트가 부모 ID를 알 때만 부모 아래에 두고, 개별 항목은 평평하게 둡니다. 단, `me`처럼 부모 없이는 대상을 특정할 수 없는 항목은 부모 아래에 둡니다(`DELETE /api/rooms/{roomId}/members/me`). 부모 ID를 모르면 평평한 컬렉션과 Body를 사용합니다(`POST /api/room-members` + `{invitationCode}`). 좋은 예 `GET /api/posts/{postId}/applications`와 `GET /api/applications/{id}`, 피할 예 `GET /api/posts/{postId}/applications/{id}`.
- 예외로 `/api/auth/**`의 인증 엔드포인트(logout, refresh, verify 등)는 기존 관용 동사를 허용합니다. 이 예외를 도메인 API로 넓히지 않습니다. 허용 예 `POST /api/auth/refresh`, 피할 예 `POST /api/trips/{tripId}/refresh`.

### 변수·메서드 이름

의존성 필드는 대상과 역할을 함께 드러냅니다. 지역 변수는 문맥이 명확하면 `search`, `request`처럼 간단히 쓰되,
서로 다른 회원·모집을 다루는 경우 `userId`, `searchId`, `candidateSearchId`, `requestId`, `roomId`처럼 구분합니다.

| 대상 | 사용 예 | 피할 예 |
| --- | --- | --- |
| 소유 도메인 Repository | `companionSearchRepository`, `companionRequestRepository` | `searches`, `requests` |
| 조회 조합 Repository | `companionQueryRepository`, `tripQueryRepository` | `queries`, `queryRepo` |
| 다른 도메인 Service | `userService`, `roomService`, `destinationService` | `users`, `rooms`, `service` |
| 공통 협력 객체 | `eventPublisher` | `publisher`처럼 역할이 불명확한 축약 |
| 권한 조건 조회 | `findAccessible(userId, searchId)` | 사용자와 대상 ID 순서 혼용 |
| 잠금 조회 | `findByIdForUpdate`, `findAccessibleForUpdate`, `findBySearchPairForUpdate` | 이름에서 잠금을 알 수 없는 조회 |

동일 역할은 Trip·Chat과 같은 용어를 사용합니다. `ForUpdate`는 실제 쓰기 잠금 조회에만 붙이고,
사용자 조건이 있는 Repository 메서드는 사용자 ID를 먼저 받습니다.

## 계층별 규칙

| 계층 | 둘 수 있는 것 | 두면 안 되는 것 | 의존 가능 대상 |
| --- | --- | --- | --- |
| presentation | Controller, `XxxApi` 인터페이스, 요청/응답 DTO, 입력 검증(`@Valid`), 예외 핸들러 | 비즈니스 로직, Repository 직접 호출, 엔티티를 응답으로 그대로 반환 | application |
| application | 유스케이스 서비스, `@Transactional`, out 포트 인터페이스, 서비스 입출력 DTO(Command/Result) | JPA/MyBatis/QueryDSL 코드, `RedisTemplate`·`RestClient` 등 기술 구현 클래스, Spring Data 타입, presentation의 요청 DTO | domain |
| domain | `@Entity` 도메인 모델과 비즈니스 로직, 값 객체, 도메인 예외·에러 코드, 리포지토리 순수 인터페이스 | Spring 빈 애너테이션(`@Service`, `@Component`), `org.springframework` import, 다른 계층 참조 | 없음(JPA 애너테이션 `jakarta.persistence`와 Lombok은 허용) |
| infrastructure | Spring Data JPA 인터페이스, QueryDSL, MyBatis Mapper, 외부 연동 어댑터, 기술 설정(Config) | 비즈니스 규칙 판단 | domain, application(포트 구현용) |

- 외부에서 들어오는 요청·메시지를 받는 코드는 `presentation`, 외부로 나가는 저장·발송·호출 구현은 `infrastructure`에 둡니다. 같은 기술이라도 방향에 따라 계층이 달라집니다. 예외로 클라이언트에게 실시간 이벤트를 내보내는 리스너는 클라이언트와의 계약이므로 `presentation/event/`에 둡니다(위 패키지 규칙).
- 서비스는 흐름 조정(조회, 호출 순서, 트랜잭션)만 담당합니다. application에서 쓰는 스프링 기능은 `@Service`, `@Transactional`, 이벤트 발행처럼 특정 기술 구현에 묶이지 않는 것으로 한정합니다.
- 서비스는 **자기 도메인의 Repository와 Query Repository만 직접 주입받습니다. 다른 도메인의 Repository를 직접 참조하지 않습니다.** 읽기 전용 `find`·`exists`·잠금 조회도 예외가 아닙니다.
- 다른 도메인의 규칙 실행·상태 변경·이용 가능 판단은 해당 도메인의 Service를 호출합니다. 예: `DestinationService.isAvailable`, `UserService.lockActiveUsers`, `RoomService.join`.
- 다른 도메인의 데이터가 포함된 목록·상세·존재 여부의 조합 조회는 호출 도메인의 Query Repository에서 필요한 값만 DTO로 반환합니다. SQL에서 다른 도메인 테이블을 조인하는 것과 그 Repository를 서비스에 주입하는 것은 구분합니다.
- 서비스 사이에는 필요한 결과·ID·DTO만 전달합니다. 다른 도메인의 엔티티를 받아 상태를 직접 바꾸지 않습니다. 순환 참조가 생기면 소유 책임을 다시 정리하거나 공통 로직을 도메인·별도 서비스로 분리합니다.
- 기존 코드에 직접 Repository 참조가 남아 있더라도 허용 패턴으로 간주하지 않습니다. 해당 기능을 정리할 때 위 Service 경계에 맞춥니다.
- 하나의 서비스에서 도메인 Repository와 Query Repository를 함께 주입받습니다. 조회·변경만을 이유로 서비스를 나누지 않으며, 기본 구현은 `TripService`를 따릅니다. 배치 작업의 선점·재시도처럼 실행 흐름과 트랜잭션 경계가 다르면 별도 서비스를 유지할 수 있습니다.
- 의존성 필드는 타입의 대상과 역할을 드러냅니다. 예: `tripRepository`, `tripQueryRepository`, `companionRequestRepository`, `roomService`, `eventPublisher`. `users`, `requests`, `service` 같은 축약명은 사용하지 않습니다.
- presentation이 application 밖을 참조할 수 있는 예외는 다음과 같습니다.
  - 컨트롤러가 인증 주체로 받는 `auth.domain.AuthenticatedAccount`
  - 백그라운드 진입점과 실시간 이벤트 리스너(`presentation/event/`)가 수신하는 `domain.event` 이벤트. 이벤트에는 식별자 같은 불변 값만 담고, 작업 상태는 application 서비스에서 다시 조회합니다.
  - 요청 DTO의 검증 애너테이션이 참조하는 domain의 규칙 상수(아래 "규칙 상수")
  - 요청·응답 DTO가 API 값으로 쓰는 domain enum(예: `PlaceCategory`, `Gender`). 값 목록을 DTO에 다시 정의하지 않고 요청 바인딩·OpenAPI 문서에 그대로 사용합니다. enum 상수 이름이 곧 API 계약 값이므로 이름을 바꾸거나 상수를 지우면 API 변경으로 다룹니다.

## 도메인 규칙의 위치

다른 객체가 어떤 객체의 내부를 알게 되면 결합도가 높아져 변경이 어려워집니다. 그래서 **도메인 규칙은 그 규칙에 필요한 데이터를 가진 객체에게 맡깁니다.**

### 규칙을 가진 객체에게 맡기기

- 엔티티는 생성자와 변경 메서드에서 자신의 불변식을 직접 검증합니다. 위반하면 `ErrorCode`를 담은 `BusinessException`을 던집니다.
- 소유권·상태 검증을 별도 호출해야만 안전한 변경 API를 만들지 않습니다. 공개 업무 메서드가 필요한 검증을 내부에서 반드시 수행하고, 해당 메서드만 사용하는 검증은 private으로 둡니다. 도메인 내부 협력을 위한 생성자·메서드는 package-private으로 제한할 수 있습니다.
- 서비스와 컨트롤러는 엔티티의 값을 꺼내 비교하거나 문자열 형식을 검사해 도메인 규칙을 판단하지 않습니다. 객체에게 일을 시킵니다.
- 서비스에 `if (x.getStatus() == ...)` 같은 분기나 `a.getB().getC()` 체인이 생기면 그 책임을 해당 객체로 옮깁니다.
- getter는 협력에 필요한 것만 엽니다. 작성 방식은 [엔티티 getter 규칙](#엔티티-getter)을 따릅니다.

```java
// 피할 예: 서비스가 Order의 상태를 꺼내 취소 가능 여부를 판단한다
if (order.getStatus() != OrderStatus.PAID) {
    throw new BusinessException(OrderErrorCode.NOT_CANCELABLE);
}
order.changeStatus(OrderStatus.CANCELED);

// 좋은 예: 취소 규칙을 가진 Order에게 맡긴다
order.cancel();
```

### 검증의 위치와 값 객체

- 한 엔티티만 사용하는 단순 검증은 그 엔티티의 private 메서드로 둡니다. 검증만을 위한 별도 클래스를 만들지 않습니다.
- 다음 중 하나에 해당하는 값은 값 객체로 만듭니다.
  - 검증 외의 동작이 있습니다. 예: 종류 판별, 외부 입력을 보정해 생성.
  - 다른 도메인이나 계층에서 그 값의 규칙을 사용합니다.
  - 여러 엔티티나 메서드 시그니처에 같은 개념이 반복됩니다. 예: `Money`, `TravelPeriod`.
- 값 객체는 불변으로 만들고 생성자에서 검증합니다. 위반하면 `ErrorCode`를 담은 `BusinessException`을 던집니다. 한 도메인 전용이면 `<domain>/domain`, 여러 도메인이 쓰면 `common/domain`에 둡니다.
- 거절하지 않고 보정해서 만드는 경로는 생성자와 구분되는 정적 팩터리 메서드로 둡니다. 예: `Nickname.fromDisplayName(name)`.

### 규칙 상수

- 길이·패턴 같은 규칙 상수는 그 규칙을 가진 객체에 `public static final`로 선언합니다.
- 요청 DTO의 검증 애너테이션과 `@Column`은 이 상수를 참조하고, 같은 값이나 정규식을 다시 적지 않습니다.

```java
// domain
public final class Nickname {
    public static final int MAX_LENGTH = 20;
}

// presentation/dto
public record UpdateNicknameRequest(@Size(max = Nickname.MAX_LENGTH) String nickname) {
}
```

### DTO 값 검증과 변환

| 위치 | 책임 | 예시 |
| --- | --- | --- |
| Request | HTTP 필수 값·JSON 타입·날짜/enum 바인딩·허용 필드·생략과 null 구분 | `@Valid`, `@NotNull`, `@ModelAttribute`, 엄격한 역직렬화 |
| Command·Query | HTTP와 분리된 유스케이스 입력 구성. 조회 페이지·검색 조건 같은 입력 자체의 검증을 DTO 또는 유스케이스 입력 검증에서 처리 | `FindCompanionCandidatesQuery`, `PreviewCompanionCandidatesQuery` |
| 엔티티·값 객체 | 길이·범위·필수 값·소유권·상태 전환 등 업무 불변식. HTTP 밖의 생성·변경 경로에서도 보장 | `TravelPeriod`, `AgeRange`, `CompanionSearch.requestTo`, `CompanionRequest.respond` |
| Result·Response | 필요한 값의 변환과 공개 범위 적용. 저장 상태를 바꾸지 않음 | `CompanionSearchResult.from`, `CompanionSearchResponse.from` |

- 컨트롤러는 Request를 서비스에 넘기지 않고 `request.toCommand()`·`request.toQuery()`로 변환합니다. 간단한 유스케이스는 기존 DTO 인자 수 기준에 따라 값을 직접 전달할 수 있습니다.
- DTO의 검증 애너테이션만 믿고 엔티티 검증을 생략하지 않습니다. 문자열 길이는 정책이 UTF-16 길이인지 코드 포인트 수인지 구분하고, Request와 엔티티에서 서로 다른 기준으로 차단하지 않습니다.
- 길이·점수·범위 상수는 소유 도메인 객체에서 관리하고 DTO·저장 매핑·비교 계산이 공유합니다. 조회 페이지 상한처럼 엔티티의 상태와 무관한 값은 조회 입력 쪽에서 관리합니다.
- 생략·null·빈 값의 의미와 기본값은 변환 시 명시합니다. 여러 입력을 묶는다는 이유로 다른 상태로 자동 보정하거나 기존 오류·기본값을 바꾸지 않습니다.

### 공개 업무 메서드와 캡슐화

외부 호출자는 `requestTo`·`respond`처럼 업무 동작을 호출합니다. 그 동작에 필수인 검증은 내부에서 반드시 실행합니다.
`validate()`를 먼저 호출해야만 안전한 `change()`를 만들지 않습니다.

```java
public CompanionRequest requestTo(long userId, CompanionSearch other, LocalDate today) {
    requireOwnedBy(userId);
    ensureRequestableWith(other, today);
    return new CompanionRequest(this, other);
}

private void requireOwnedBy(long userId) {
    if (this.userId != userId) {
        throw new BusinessException(CompanionSearchErrorCode.COMPANION_SEARCH_NOT_FOUND);
    }
}
```

- 해당 업무 메서드에서만 사용하는 소유권·상태 검증은 `private`으로 둡니다. 같은 도메인 내부 협력만 필요한 생성자·메서드는 package-private으로 제한합니다.
- `CompanionRequest`의 생성과 `CompanionSearch.confirm`처럼 검증을 우회하면 안 되는 경로를 서비스에 공개하지 않습니다.
- 외부 작업을 시작하기 전의 사전 확인처럼 협력에 필요한 도메인 검증은 공개할 수 있습니다. 공개 검증 메서드가 있다는 이유로 실제 생성·변경의 내부 검증을 제거하지 않습니다.
- 서비스의 private 헬퍼는 조회·호출 순서·예외 변환을 묶습니다. 엔티티의 getter로 상태를 비교하는 코드를 private 헬퍼로 감추는 것만으로 도메인 캡슐화가 되지는 않습니다.
- `findAccessibleForUpdate(...).orElseThrow(...)`처럼 조회 실패를 유스케이스 오류로 만드는 것은 서비스 책임입니다. 로딩한 엔티티의 상태·소유권 불변식은 도메인 업무 메서드가 책임집니다.

### 엔티티 참조

- 독립된 다른 도메인의 엔티티는 객체 대신 `Long userId`, `Long roomId` 같은 식별자로 참조합니다. DB FK 제약은 마이그레이션에 유지합니다.
- 같은 도메인에서 생명주기를 함께 관리하는 관계는 객체 참조를 사용할 수 있습니다. 예: `TripPlace.trip`, `CompanionRequest`의 양쪽 모집, `ExpenseShare.expense`.
- 같은 도메인 객체의 상태 변경도 공개 업무 메서드 또는 도메인 내부 협력 경로로 제한합니다. 다른 도메인의 변경은 Service 경계를 거칩니다.

### 현재 시각

- 도메인 객체는 `LocalDateTime.now()`, `Year.now()`처럼 현재 시각을 직접 구하지 않고 파라미터로 받습니다. 테스트에서 시각을 고정할 수 있고, 한 유스케이스 안의 모든 판단이 같은 시각을 기준으로 하게 됩니다.
- 현재 시각은 서비스가 구해 도메인 메서드에 넘깁니다. 예: `member.leave(now)`.
- 생성·수정 시각처럼 JPA Auditing이 채우는 감사 필드(`BaseTimeEntity`)는 이 규칙의 대상이 아닙니다.

### static 규칙 모음 금지

- `XxxPolicy`·`XxxUtils` 같은 static 메서드 모음에 도메인 규칙을 두지 않습니다. 규칙은 엔티티나 값 객체로 옮깁니다. `Policy`는 교체 가능한 전략 객체에만 사용합니다.
- 도메인 지식이 없는 범용 헬퍼만 `global`에 둡니다. 만들기 전에 JDK와 Spring에 같은 기능이 있는지 확인합니다.

## Swagger 분리

Swagger 애너테이션(`io.swagger.v3.oas.annotations.*`)은 `presentation/api`의 `XxxApi` 인터페이스에만 두고, 컨트롤러는 그 인터페이스를 구현합니다. 컨트롤러에서 문서용 코드를 걷어내 요청 처리 흐름만 보이게 하기 위해서입니다.

| 위치 | 두는 것 |
| --- | --- |
| `XxxApi` 인터페이스 | `@Tag`, `@Operation`, `@ApiResponses`, `@Parameter`, `@SecurityRequirement` 등 문서 애너테이션 전부 |
| `XxxController` | `@RestController`, `@PostMapping` 등 매핑, `@Valid`, 서비스 호출과 응답 변환 |
| 요청/응답 DTO | 필드 설명용 `@Schema`는 DTO에 둡니다 |

- 컨트롤러에는 `io.swagger` import가 없어야 합니다.
- 이름은 컨트롤러와 짝을 맞춥니다(`TripController implements TripApi`).
- 기준 구현은 `trip/presentation`의 `TripApi`와 `TripController`입니다.

## 로그 규약

새 기능과 오류 경로의 로그는 아래 기준을 따릅니다. 환경별 설정·이벤트 필드·검증 방법은 [로그 구성과 요청 추적](../infrastructure/logging.md)을 참고합니다.

- 일반 로그는 SLF4J `log`를 사용하고, 고정된 메시지와 `event` 이름에 검색 필드를 `addKeyValue`로 추가합니다. 색상·출력 형식은 공통 Logback 설정에서 관리합니다.
- INFO는 주요 처리 결과, WARN은 외부 연동 실패·재시도 등 복구 가능한 실패, ERROR는 예상하지 못한 서버 장애, DEBUG는 정상 반복 조회·구독·작업 완료에 사용합니다.
- 예외 진단은 `SafeLog.atWarn(log, exception)`·`SafeLog.atError(log, exception)`를 사용합니다. 일반 `log`에 예외 객체·`getMessage()`·`toString()`을 넘기지 않습니다. `SafeLog`는 예외 메시지 대신 유형과 제한된 호출 위치를 기록합니다.
- HTTP 완료는 `RequestLoggingFilter`에서 한 번 기록합니다. 서비스·컨트롤러에서 같은 요청 완료나 예외 진단을 중복 기록하지 않고, 응답 오류 코드와 최종 상태를 로그에도 유지합니다. 예상 가능한 업무 오류에 스택을 남기지 않습니다.
- 새 비동기 실행기·스케줄러에는 `LoggingTaskDecorator`를 적용하고, 작업 범위는 `LogContext`로 관리해 종료 시 MDC를 복원합니다. 여러 요청을 묶는 작업에 최초 요청 ID를 공통으로 붙이지 않고 `taskId`·`jobId`로 구분합니다.
- WebSocket 이벤트는 `WebSocketLog`를 사용하며, 연결·해제·거절·종료 요청에 `sessionId`를 남깁니다. 수신 프레임 기록과 메시지 저장·전달 성공을 구분합니다.
- 비밀번호·토큰·쿠키·인증 코드·이메일·외부 비밀값·채팅 본문을 기록하지 않습니다. DTO·요청/응답 본문·쿼리·헤더 전체와 원문 URI·목적지를 기록하지 않고 허용된 경로 템플릿만 사용합니다.

## 포트 사용 기준

포트는 **우리 서비스가 외부 시스템을 호출할 때(out 방향)만** 만듭니다. 외부가 우리 서비스를 호출하는 쪽(in 방향)은 이미 의존 방향이 안쪽이므로 인터페이스를 두지 않습니다.

| 상황 | 포트 | 이유 |
| --- | --- | --- |
| 결제(PG), 문자/알림, 메일, 외부 API 호출 | 만든다 | 업체 교체 가능성, 테스트 시 대체, 장애 격리 |
| 메시지 발행(Kafka, RabbitMQ 등) | 만든다 | 브로커 교체, 테스트 용이성 |
| Redis 등 캐시·임시 저장소, 분산 락 | 만든다 | 기술 교체, 테스트 용이성 |
| 파일 저장소(S3 등) | 만든다 | 로컬/클라우드 구현 교체 |
| RDB 저장/조회 | 만들지 않는다 | 리포지토리 순수 인터페이스로 대체(아래 리포지토리 규약) |
| Controller → Service | 만들지 않는다 | in 방향은 이미 의존 방향이 올바름 |

### 이름 규칙

- 포트는 맡은 역할로 이름 짓습니다. 예: `RefreshTokenStore`, `PasswordHasher`, `VerificationEmailSender`.
- 구현 클래스는 포트 이름 앞에 기술이나 업체 이름을 붙입니다. 예: `RedisRefreshTokenStore`, `SmtpVerificationEmailSender`.
- `Port`, `Adapter` 접미사는 붙이지 않습니다.
- 포트 메서드의 파라미터와 반환값에는 외부 기술 타입(업체 SDK 객체, `ResponseEntity` 등)을 쓰지 않고 도메인 타입이나 application 전용 DTO를 씁니다.

```java
// application/port/out
public interface PaymentGateway {
    PaymentResult pay(PaymentRequest request);
}

// infrastructure/payment
@Component
class TossPaymentGateway implements PaymentGateway {
    public PaymentResult pay(PaymentRequest request) {
        // 업체 API 호출 및 응답 변환
    }
}
```

## 리포지토리 규약

서비스는 domain의 **순수 리포지토리 인터페이스**와 application의 **조회 전용 인터페이스**를 주입받습니다. `JpaRepository`를 상속한 인터페이스는 infrastructure에만 둡니다.

### 기본 구조

```java
// domain: 스프링 import 없음, 서비스가 실제로 쓰는 메서드만 선언
public interface OrderRepository {
    <S extends Order> S save(S order);
    Optional<Order> findById(Long id);
    List<Order> findByMemberIdAndStatus(Long memberId, OrderStatus status);
}

// infrastructure/persistence: Spring Data가 구현을 자동 생성
public interface OrderJpaRepository extends OrderRepository, JpaRepository<Order, Long> {
}
```

- `save`, `findById`처럼 `JpaRepository`와 시그니처가 같은 메서드는 Spring Data 기본 구현이 연결됩니다. `save`는 `JpaRepository`와 같은 제네릭 형태(`<S extends T> S save(S)`)로 선언합니다.
- infrastructure 타입(`OrderJpaRepository`)으로 `save`를 호출하는 곳이 있으면 그 인터페이스에서 `save`를 `@Override`로 다시 선언합니다. domain의 `save(Order)`와 `CrudRepository`의 `save(Object)`는 erasure가 달라 두 메서드가 합쳐지지 않으므로, 다시 선언하지 않으면 호출부에서 `reference to save is ambiguous` 컴파일 오류가 납니다.
- `findBy...` 쿼리 메서드는 domain 인터페이스에 선언해도 메서드 이름으로 쿼리가 생성됩니다.
- `@Query`만 필요한 메서드는 infrastructure 인터페이스에서 같은 메서드를 `@Override`로 다시 선언하고 거기에 `@Query`를 붙입니다. 스프링 애너테이션을 domain에 두지 않기 위해서입니다.
- domain 인터페이스의 시그니처에는 Spring 타입을 쓰지 않습니다(예: `Limit` 대신 `int size`).
- `@Query`나 쿼리 메서드는 그대로 쓰고 `Pageable`·`Limit` 같은 Spring Data 타입으로 바꾸기만 하면 되는 메서드는, infrastructure 인터페이스에 Spring 타입을 받는 메서드를 선언하고 domain 메서드를 `default` 메서드로 구현해 위임합니다. 쿼리 실행 방식이 바뀌지 않고 추가 클래스가 필요 없습니다.
- 쿼리 메서드 이름이나 `@Query`만으로 만들 수 없는 메서드는 아래 "일부 메서드를 직접 구현할 때"를 따릅니다.
- domain 인터페이스에는 application이 실제로 쓰는 메서드만 선언합니다. 테스트 정리(`deleteAllInBatch` 등)처럼 그 밖의 연산이 필요한 테스트는 infrastructure 타입(`OrderJpaRepository`)을 주입받습니다.
- 리포지토리에 메서드를 추가하면 `DatabaseIntegrationTest` 기반 통합 테스트로 실제 쿼리가 동작하는지 확인합니다.

### 엔티티 조회와 조합 조회

- 업무를 수행할 엔티티의 조회·저장·잠금은 도메인 Repository에 둡니다. 단순 조회라는 이유만으로 Query Repository로 옮기지 않습니다.
- 여러 테이블을 조인해 필요한 데이터를 조합하는 조회는 Query Repository에 두고 DTO로 반환합니다. 예: `TripQueryRepository`의 여행·여행지·참여 권한 조회, 여행 장소·장소 정보 조회.
- SQL에 조인이나 서브쿼리가 있다는 이유만으로 모두 Query Repository로 옮기지 않습니다. 변경 대상 엔티티를 권한 조건과 함께 잠그는 `TripRepository.findAccessibleForUpdate`와 엔티티 연관을 로딩하는 fetch join은 도메인 Repository에 둘 수 있습니다.
- 인터페이스(`OrderQueryRepository`)는 `application/port/out`에 두고, 구현(`OrderQueryRepositoryImpl`)은 `infrastructure/persistence`에 둡니다.
- 조회 결과는 엔티티가 아니라 조회 전용 DTO로 반환합니다.
- 다른 도메인의 데이터가 포함된 조합 조회도 필요한 필드만 Query Repository로 조회합니다. 다른 도메인의 규칙을 실행하거나 상태를 바꿀 때는 해당 Service를 호출합니다. 예: 후보의 공개 프로필은 Query Repository, 채팅방 생성·참여는 `RoomService`, 알림 생성은 `NotificationService`.
- 여행지 이용 가능 여부처럼 다른 도메인이 관리하는 공통 판단은 해당 Service에 맡깁니다. Trip·Companion은 `DestinationService.isAvailable`을 사용하고, 기능별 오류 응답과 후속 처리는 각 호출자가 담당합니다. 서비스 호출은 기존 트랜잭션에 참여하며 잠금·재검증 시점을 유지합니다.
- 조회는 업무 상태를 저장하거나 쓰기 잠금을 획득하지 않습니다. 시각에 따라 달라지는 표시 상태는 도메인에서 계산하고, 실제 상태 전환은 변경 작업 안에서 검증·저장합니다.

### Query Repository를 선택하는 기준

Query Repository는 화면 조회라는 이유로 만드는 별도 서비스가 아닙니다. **조합해서 읽을 데이터와 변경할 도메인 엔티티를 구분**하는 경계입니다.

| 필요한 작업 | 선택 | 예시 |
| --- | --- | --- |
| 소유 엔티티 조회·저장·변경·잠금 | 소유 도메인 Repository | 본인 모집 조회, 요청 수락 대상 잠금 |
| 여러 테이블의 값을 조합한 결과·집계·매칭 조건 조회 | 소유 도메인의 Query Repository | Trip의 여행·여행지·멤버십 상세, Companion 후보·공개 프로필·상호 조건 |
| 다른 도메인이 관리하는 규칙이나 상태 변경 | 대상 도메인 Service | 여행지 활성 판단, 회원 잠금, 채팅방 생성·참여, 알림 생성 |
| 변경 대상 엔티티의 권한 조건·연관 로딩 | 도메인 Repository에 유지 | `findAccessibleForUpdate`의 멤버십 조건, 같은 도메인 연관의 fetch join |

- 단순 GET·화면 조회라는 이유로 엔티티 조회를 Query Repository로 옮기지 않습니다. 반대로 변경 유스케이스 안에서도 조합된 읽기 결과가 필요하면 Query Repository를 사용할 수 있습니다.
- SQL에 JOIN·서브쿼리가 있다는 사실만으로 분리하지 않습니다. 엔티티를 받아 업무를 수행하는지, 읽기 전용 조합 결과가 필요한지로 판단합니다.
- Query Repository는 업무 상태를 저장하거나 쓰기 잠금을 획득하지 않습니다. 존재 여부를 조회해도 도메인 정책을 대신 실행하지 않습니다.
- 입력은 ID 또는 필요한 값만 담은 application Query DTO, 출력은 DTO·스칼라로 제한합니다. 엔티티와 지연 로딩 연관을 Query Repository의 입력·출력으로 전달하지 않습니다.
- `CompanionCandidateMatchQuery.from(...)`처럼 엔티티를 조회 조건으로 변환하는 매핑은 application에서 수행할 수 있습니다. DTO에는 엔티티를 보관하지 않고 ID·불변 값 객체·기준일만 담습니다. 변환은 도메인 상태를 바꾸지 않습니다.

```java
// 자기 도메인의 업무 엔티티는 소유 Repository에서 조회한다.
CompanionSearch search = companionSearchRepository.findAccessible(userId, searchId)
        .orElseThrow(this::searchNotFound);

// 다른 도메인의 정책은 해당 Service가 판단한다.
boolean destinationAvailable = destinationService.isAvailable(search.getDestinationId());

// 사용자 프로필을 조합하는 읽기는 자기 Query Repository에 불변 조건을 전달한다.
boolean candidateMatches = companionQueryRepository.isMatchingCandidate(
        CompanionCandidateMatchQuery.from(search, today, candidateSearchId));
```

### 일부 메서드를 직접 구현할 때

쿼리 메서드 이름이나 `@Query` 선언만으로 만들 수 없는 메서드에 적용합니다. `EntityManager`·QueryDSL·MyBatis처럼 다른 방식으로 구현해야 하는 경우입니다. 간단한 메서드는 선언만 해서 Spring Data 구현을 쓰고, 이런 메서드만 직접 구현합니다. 아래 예시는 MyBatis를 썼지만 구현 방식과 무관하게 같은 구조를 씁니다.

서비스가 `TripRepository` 타입으로 주입받는 한 그 타입의 빈은 **하나만** 있어야 합니다. 같은 인터페이스의 구현을 둘 이상 빈으로 등록하면(예: JPA 구현과 MyBatis 구현) `NoUniqueBeanDefinitionException`이 발생합니다. 메서드 일부만 직접 구현해야 하면 아래 중 하나를 씁니다.

| 방법 | 빈 수 | 사용 시점 |
| --- | --- | --- |
| A. Spring Data 커스텀 구현 | 1 | 일부 메서드만 직접 구현하고 인터페이스는 하나로 유지할 때(**기본값**) |
| B. 직접 만든 어댑터가 위임 | 1 | 메서드별 구현을 명시적으로 통제해야 할 때 |
| C. 역할별 인터페이스 분리 | 2(타입도 2개) | 직접 구현할 메서드가 조회 전용일 때(위 "복잡한 조회") |

#### A. Spring Data 커스텀 구현

Spring Data 프록시는 하나지만 메서드마다 처리할 곳을 다르게 연결합니다. `save`, `findById`는 `SimpleJpaRepository`로, 커스텀 메서드는 `Impl` 클래스로 위임됩니다.

```java
// domain
public interface TripRepository {
    <S extends Trip> S save(S trip);                       // JPA 기본 구현
    Optional<Trip> findById(Long id);                      // JPA 기본 구현
    List<Trip> findByComplexCondition(TripSearch search);  // 직접 구현(예시는 MyBatis)
}

// infrastructure/persistence
interface TripRepositoryCustom {
    List<Trip> findByComplexCondition(TripSearch search);
}

@RequiredArgsConstructor
class TripRepositoryCustomImpl implements TripRepositoryCustom {
    private final TripMapper tripMapper;                   // MyBatis

    public List<Trip> findByComplexCondition(TripSearch search) {
        return tripMapper.findByComplexCondition(search);
    }
}

public interface TripJpaRepository
        extends TripRepository, TripRepositoryCustom, JpaRepository<Trip, Long> {
}
```

- 구현 클래스 이름은 기본 설정에서 `커스텀 인터페이스 이름 + Impl`이어야 합니다.
- 서비스는 `TripRepository` 하나만 주입받습니다.
- `Impl` 클래스는 자신이 속한 `TripJpaRepository`를 주입받지 않습니다. 순환 참조가 됩니다. `EntityManager`, QueryDSL, Mapper를 직접 사용합니다.

#### B. 직접 만든 어댑터가 위임

어댑터 클래스가 `TripRepository`를 구현하고 메서드별로 JPA나 MyBatis에 위임합니다.

```java
// infrastructure/persistence
interface TripJpaRepository extends JpaRepository<Trip, Long> {
    // TripRepository를 상속하지 않는다
}

@Repository
@RequiredArgsConstructor
class DelegatingTripRepository implements TripRepository {
    private final TripJpaRepository jpa;
    private final TripMapper mapper;

    public <S extends Trip> S save(S trip) { return jpa.save(trip); }
    public Optional<Trip> findById(Long id) { return jpa.findById(id); }
    public List<Trip> findByComplexCondition(TripSearch search) {
        return mapper.findByComplexCondition(search);
    }
}
```

- `TripJpaRepository`가 `TripRepository`를 상속하면 `TripRepository` 타입 빈이 두 개가 되므로 상속하지 않습니다.
- 모든 메서드에 위임 코드를 써야 하므로 A로 해결되지 않을 때만 씁니다.

#### JPA를 거치지 않고 조회한 객체

- MyBatis나 네이티브 SQL 매핑처럼 JPA를 거치지 않고 만든 객체는 영속성 컨텍스트가 관리하지 않습니다. 상태를 바꿔도 변경 감지가 동작하지 않아 DB에 반영되지 않습니다.
- 이렇게 조회한 결과는 읽기 전용으로만 씁니다. 수정이 필요하면 JPA(`findById` 등)로 엔티티를 다시 조회해 변경합니다.
- `Impl`에서 `EntityManager`의 JPQL이나 QueryDSL로 조회한 엔티티는 JPA가 관리하므로 해당하지 않습니다.
