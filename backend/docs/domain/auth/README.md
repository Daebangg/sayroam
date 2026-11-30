# 인증 (`auth`)

이메일·소셜 가입과 로그인, 토큰 갱신·폐기, 본인 확인 후 비밀번호 변경·탈퇴를 담당합니다.
프로필 조회·부분 수정은 [회원 도메인](../user/README.md)에서 설명합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/auth/csrf` | 인증 없음 | [CSRF 쿠키 준비](email-verification.md) |
| `POST` | `/api/auth/email-verifications` | 인증 없음·CSRF | [가입 코드 발급·재발송](email-verification.md) |
| `POST` | `/api/auth/email-verifications/verify` | 인증 없음·CSRF | [가입용 증명 발급](email-verification.md) |
| `POST` | `/api/auth/signup` | 인증 없음·CSRF | [회원가입](signup.md) |
| `POST` | `/api/auth/login` | 인증 없음·CSRF | [이메일 로그인](login.md) |
| `POST` | `/api/auth/refresh` | Refresh 쿠키·CSRF | [토큰 갱신](refresh-token.md) |
| `POST` | `/api/auth/logout` | CSRF·Refresh 쿠키 선택 | [현재 로그인 폐기](logout.md) |
| `GET` | `/api/auth/social/providers` | 인증 없음 | [활성 소셜 공급자 조회](social-auth.md) |
| `POST` | `/api/auth/social/{provider}/authorizations` | 인증 없음·CSRF | [소셜 인증 시작](social-auth.md) |
| `GET` | `/api/auth/social/{provider}/callback` | state·브라우저 바인딩 | [공급자 콜백](social-auth.md) |
| `POST` | `/api/auth/social/results/exchange` | CSRF·브라우저 바인딩 | [일회성 결과 교환](social-auth.md) |
| `POST` | `/api/auth/social/signup` | 인증 없음·CSRF | [기존 가입 티켓 처리](social-auth.md) |
| `POST` | `/api/auth/account-verifications` | Bearer·CSRF | [계정 관리용 코드 발급](account-verification.md) |
| `POST` | `/api/auth/account-verifications/verify` | Bearer·CSRF | [목적별 계정 증명 발급](account-verification.md) |
| `PATCH` | `/api/auth/password` | Bearer·CSRF | [로그인 중 비밀번호 변경](password-change.md) |
| `POST` | `/api/auth/password-reset-verifications` | 인증 없음·CSRF | [비밀번호 찾기 코드 발급](password-reset.md) |
| `POST` | `/api/auth/password-reset-verifications/verify` | 인증 없음·CSRF | [비밀번호 재설정 증명 발급](password-reset.md) |
| `POST` | `/api/auth/password-reset` | 인증 없음·CSRF | [비밀번호 재설정](password-reset.md) |
| `POST` | `/api/auth/account-deletion` | Bearer·CSRF | [회원 탈퇴](account-deletion.md) |

## 정책

| 주제 | 기준 | 상세 |
| --- | --- | --- |
| 인증 수단 | `/api/auth/**`의 상태 변경 요청은 Bearer 유무와 관계없이 CSRF를 확인합니다. 일반 보호 API는 Bearer를 사용합니다. | [로그인·CSRF](login.md) |
| 공통 입력 | 이메일 정규화와 비밀번호·닉네임 기준을 가입·로그인·변경에서 일관되게 적용합니다. 신규 비밀번호와 기존 로그인 비밀번호의 허용 범위는 다릅니다. | [입력 정책](input-policy.md) |
| 실패 제한 | 로그인 실패와 이메일 코드 발급·검증의 한도·대기시간을 구분합니다. | [입력 정책](input-policy.md), [이메일 인증](email-verification.md) |
| 가입 증명 | 검증한 이메일의 증명을 일회성 소비한 뒤 DB에 저장하며, 저장 실패 시 증명을 자동 복구하지 않습니다. | [회원가입](signup.md) |
| 토큰 수명주기 | Refresh 교체·재사용 탐지·동시 요청과 현재 로그아웃의 처리 범위를 구분합니다. | [갱신](refresh-token.md), [로그아웃](logout.md) |
| 본인 확인 | 비밀번호 변경·탈퇴 증명은 회원·이메일·목적·인증 버전에 바인딩합니다. 로그인 없이 진행하는 재설정은 별도 목적과 저장소를 사용합니다. | [계정 본인 확인](account-verification.md), [재설정](password-reset.md) |
| 로그인 무효화 | 비밀번호 변경·재설정·탈퇴의 DB 반영과 인증 버전 변경을 함께 처리합니다. | [비밀번호 변경](password-change.md), [탈퇴](account-deletion.md) |
| 사용자 상태 변경 | Auth는 증명 소비와 쓰기 트랜잭션을 조정하고, 회원 생성·연결·비밀번호 변경·탈퇴는 UserService에 위임합니다. 관련 데이터 정리도 각 도메인 Service를 사용합니다. | [회원 도메인](../user/README.md), [탈퇴](account-deletion.md) |
| 소셜 인증 | state·브라우저 바인딩·복귀 주소와 일회성 결과 코드를 확인합니다. 자동 가입·동일 이메일·기존 티켓 처리 기준을 구분합니다. | [소셜 인증](social-auth.md) |
| 결과 불확실 | 코드·증명 소비나 DB 커밋 결과가 불확실할 수 있습니다. 변경 요청의 자동 반복과 증명 복구 여부는 기능별 실패 정책을 따릅니다. | 각 기능의 `정책` 항목 |

## 검증

`AuthIntegrationTests`, 소셜 로그인·계정 연결 통합 테스트가 가입·인증·갱신·폐기·비밀번호·탈퇴 정책을 확인합니다.

## 관련 문서

- [회원 라우터와 정책](../user/README.md)
- [공통 이메일 템플릿](../../infrastructure/email-templates.md)
- [도메인 문서 목록](../README.md)
- [인증 Controller](../../../src/main/java/com/daebangg/sayroam/auth/presentation/controller/)
