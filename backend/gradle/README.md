# 데이터베이스 마이그레이션

스키마 변경은 Flyway Gradle 명령으로만 실행합니다. 앱은 자동 마이그레이션을 하지 않고
`ddl-auto=validate`로 엔티티 매핑을 검증합니다. 빈 DB에서는 먼저 마이그레이션을 실행해야 앱이 시작됩니다.

## 처음 실행

저장소 루트 기준입니다. 먼저 Docker와 앱의 개인 설정 파일을 준비합니다.
설정 방법은 [앱 개발 환경](../README.md)과 [Docker 환경](../../docker/README.md)을 참고하세요.

```bash
# MySQL·Redis를 기동한다. 기존 MySQL 볼륨과 데이터는 유지한다.
./backend/gradlew -p backend dockerInit

# 적용된 버전과 미적용 버전 확인
./backend/gradlew -p backend flywayInfo

# 미적용 마이그레이션을 순서대로 반영
./backend/gradlew -p backend flywayMigrate

# 적용 이력과 SQL 파일의 체크섬 검증
./backend/gradlew -p backend flywayValidate

# 준비된 DB를 사용해 앱 실행
./backend/gradlew -p backend bootRun --args='--spring.profiles.active=local'
```

`dockerInit`은 MySQL 프로세스·DB·계정과 Redis를 준비합니다. Docker 초기 SQL로 테이블을 만들지 않습니다.
기존 볼륨에서는 초기 SQL이 다시 실행되지 않으므로 버전 갱신은 `flywayMigrate`가 담당합니다.
명령을 재실행하면 미적용 버전만 실행하며, 이미 최신 버전이면 변경하지 않습니다.

## 연결 설정

Gradle 명령은 `backend/config/application-local.properties`의 다음 세 키를 읽습니다.
앱을 `local` 프로필로 실행할 때와 같은 접속 정보입니다.

| 설정 키 | 우선 적용되는 환경변수 |
| --- | --- |
| `spring.datasource.url` | `SPRING_DATASOURCE_URL` |
| `spring.datasource.username` | `SPRING_DATASOURCE_USERNAME` |
| `spring.datasource.password` | `SPRING_DATASOURCE_PASSWORD` |

셸 환경변수가 파일보다 우선합니다. 파일 없이 실행하려면 환경변수 세 개를 모두 지정합니다.
명령 시작 시 호스트·포트·DB명을 표시합니다. 비밀번호와 URL 쿼리는 별도로 출력하지 않습니다.
실제 접속값은 커밋하지 않으며, Docker의 `.env`를 앱이나 Flyway가 읽지는 않습니다.

이 Gradle 연동은 위 세 키를 직접 읽습니다. Spring의 전체 프로필·설정 로더를 실행하지 않으므로
`${...}` 참조, `spring.config.import`, 별도 프로필 파일은 지원하지 않습니다.
파일에는 직접 값을 적고 환경별 재정의는 `SPRING_DATASOURCE_*`로 통일합니다.
`-Dflyway.url` 등 별도의 Flyway 연결 설정은 사용하지 않습니다.
IntelliJ Run Configuration에만 지정한 환경변수는 터미널에 전달되지 않습니다.
운영에서 실행할 때는 세 환경변수를 모두 명시해 로컬 설정과 섞이지 않게 합니다.

## Alembic과 비교

| Alembic | Flyway 명령 기반 구성 |
| --- | --- |
| `alembic current`, `history` | `flywayInfo`로 적용·대기 상태 조회 |
| `alembic upgrade head` | `flywayMigrate` |
| `alembic revision -m ...` | 다음 버전 SQL 파일 직접 추가 |
| `revision --autogenerate` | 이 구성에는 자동 변경 감지 없음. 엔티티 변경과 SQL을 함께 작성 |
| `alembic_version` | `flyway_schema_history` |
| `alembic downgrade` | 일반 되돌리기 명령을 제공하지 않음. 후속 변경 SQL로 복구 |

`flywayValidate`는 적용 이력과 파일의 일관성을 검사합니다. DB의 모든 FK·인덱스나 수동 변경을
검증하는 기능은 아닙니다. 앱의 Hibernate validate와 주요 DB 제약 테스트를 함께 사용합니다.

## 변경 파일 규칙

위치는 `src/main/resources/db/migration/`입니다.

```text
V1__create_initial_schema.sql
V2__add_user_auth_version.sql
```

현재 V1은 업무 테이블 17개를 생성하며 Flyway는 이력 테이블을 별도로 만듭니다.
V2는 비밀번호 변경 시 모든 기존 로그인을 차단하기 위한 `users.auth_version`을 추가합니다.
샘플 데이터는 포함하지 않습니다. enum은 현재 Hibernate/MySQL 매핑에 맞춘 MySQL ENUM입니다.

V17은 `notification.event_key`와 `deleted_at`을 추가합니다. 기존 알림은 내용·대상·읽음 상태를
유지하며 `legacy:notification:<알림 ID>`로 사건 식별값을 채웁니다. 이 접두사는 기존 데이터용으로
예약하고 새 사건에는 사용하지 않습니다. 수신자와 사건 식별값 조합은 UNIQUE이며,
삭제 시각을 기록한 알림도 이 제약에 포함되어 같은 사건의 알림 재생성을 막습니다.
신규 생성에서는 이 접두사를 대소문자 구분 없이 거부하며, 이미 이관된 기존 알림의 JPA 복원에는 생성 검증을 적용하지 않습니다.

V18은 기존 `notification.type` ENUM 값과 순서를 유지하면서 `WELCOME`을 추가합니다.
수신자·삭제 시각·읽음 시각·ID 인덱스를 추가해 개수 집계, 미읽음 커서 조회와 전체 읽음 처리를 지원합니다.
기존 회원에게 축하 알림을 소급 생성하거나 기존 알림을 변경하지 않습니다. 앱 자동 마이그레이션은
꺼져 있으므로 신규 앱 실행 전 `flywayMigrate`로 V18까지 적용합니다.

V20은 기존 알림 유형과 대상 ENUM을 유지하며 `COMPANION_MATCH_FOUND`·`COMPANION_SEARCH`를 추가하고,
모집별 최신 탐색 작업 조회를 위한 `(search_id, id)` 인덱스를 추가합니다. 기존 알림 내용·읽음·삭제 상태는
변경하지 않으며 과거 후보 발견에 대한 알림을 일괄 생성하지 않습니다. 새 앱 실행 전에 V20까지 적용합니다.
기존 발견 알림은 보존합니다. 현재 알림 조회 정책은 [알림 안내](../docs/domain/notification/README.md)를 참고하세요.

V27은 `room.room_type`에 `TRIP`·`COMPANION` 유형을 추가합니다. 기존 방은 여행 연결을 우선하여
`TRIP`으로, 여행 연결 없이 동행 요청에만 연결된 방은 `COMPANION`으로 채웁니다. 어느 쪽에도
연결되지 않은 과거 방은 `TRIP`으로 보존하며 방·참여자·메시지는 삭제하지 않습니다. 새 방은
용도별 정적 팩터리로 생성하며, 새 앱 실행 전에 V27까지 적용합니다.

V28은 `companion_search.status`에 동행 확정 상태인 `CONFIRMED`를 추가합니다. 새 수락 처리에서는
양쪽 모집을 확정하고 두 회원의 채팅방을 함께 생성합니다. 기존 수락 요청과 모집의 상태는 소급
변경하지 않으며, 과거 요청의 채팅방을 일괄 생성하지 않습니다. 새 앱 실행 전에 V28까지 적용하고,
새 모집 상태를 지원하는 화면을 먼저 또는 함께 배포합니다.

V45는 이전 동행의 `companion_discovery`, `companion_matching_job`, `companion_request`, `companion_search`를 삭제합니다.
적용 전에 이력 보관이 필요하면 백업하고, 이 테이블을 사용하는 이전 서버를 중지합니다. 삭제한 이력은 새 모집글로 이관되지 않습니다.
모집글·여행·채팅방·방 멤버·메시지·알림 데이터는 변경하지 않습니다. 구 알림의 DB ENUM 값은 기존 행을 보존하기 위해 유지합니다.

V46에서 추가한 `notification.context`에는 새 모집 알림을 생성할 때의 모집글 제목을 저장합니다. 기존 알림은 그대로 둡니다.
V47은 V46에서 추가한 `users.age_visible`과 `users.gender_visible`을 삭제합니다.
이 두 열을 참조하는 구버전 서버를 중지한 뒤 적용합니다. 성별과 생년월일 데이터는 유지됩니다.

- 공유 환경에 적용된 SQL은 수정하지 않고 다음 버전을 추가합니다.
- PR 머지 전 다른 작업과 버전 번호가 겹치는지 확인합니다.
- 엔티티와 SQL은 같은 변경에 포함합니다. FK·UNIQUE·NULL 허용 여부도 함께 검토합니다.
- 기존 DB를 암묵적으로 이력에 등록하지 않습니다(`baselineOnMigrate=false`).
- 스키마 삭제 명령은 비활성화되어 있습니다(`cleanDisabled=true`).
- 최초 V1 이후의 변경도 빈 DB에서 전체 적용과 이전 버전에서 갱신을 확인합니다.

MySQL DDL은 실패 시 전체가 롤백되지 않을 수 있습니다. 실패하면 재실행 전에 적용 이력과
실제 생성된 테이블을 확인하고 실패 원인을 해결해야 합니다. `repair`는 테이블을 되돌리는 명령이
아니므로 오류를 숨기려고 실행하지 않습니다. 데이터가 있는 DB는 복구 SQL을 먼저 검토합니다.

## 검증

```bash
./backend/gradlew -p backend test
```

테스트는 Testcontainers의 임시 MySQL 8.4에서 명시적으로 마이그레이션한 다음 앱 매핑을 검증합니다.
Docker가 필요하며 개인 개발 DB는 사용하지 않습니다. 최초 적용, 재실행, 업무 테이블 수,
JPA 저장·조회, Auditing, nullable 여행 기간, 주요 UNIQUE·FK 제약을 검사합니다.

Flyway 플러그인과 MySQL 모듈은 Spring Boot 4.1.2의 관리 버전인 12.4.0에 맞춰져 있습니다.
Spring Boot를 올릴 때 두 버전을 함께 확인합니다.
