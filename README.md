# SayRoam

여행 계획·롬 메이트 매칭·채팅을 제공하는 프로젝트입니다.
코드 작성 규칙과 도메인·개발 문서는 [아키텍처](backend/docs/architecture/README.md),
이슈·브랜치·커밋·PR 작업은 [AGENTS.md](AGENTS.md)를 기준으로 합니다.

## 프로젝트 구성

| 경로 | 역할 |
| --- | --- |
| `backend/` | Java 21·Spring Boot·Gradle |
| `frontend/` | React·TypeScript·Vite·pnpm |
| `docker/` | 로컬 MySQL·Redis |
| `Makefile` | 영역별 명령의 공통 진입점 |

## 시작 순서

1. Java 21·Docker·Compose·GNU Make와 프론트엔드의 고정 Node.js·pnpm 버전을 준비합니다.
2. `make env-init`을 실행하고 개인 DB·Redis·서명 키 설정을 맞춥니다.
3. `make frontend-install` → `make docker-up` → `make db-info` → `make db-migrate` → `make db-validate`를 실행합니다.
4. 서로 다른 터미널에서 `make backend-run`, `make frontend-run`을 실행합니다.

설정 파일은 없는 경우에만 복사하며 비밀값을 저장소에 넣지 않습니다. DB 변경은 명시적 마이그레이션으로 실행합니다.

## 주요 명령

| 작업 | 명령 |
| --- | --- |
| 도움말 | `make help` |
| 실행 | `make backend-run` / `make frontend-run` |
| 검사 | `make backend-test` / `make frontend-check` |
| 영역별 빌드 | `make backend-build` / `make frontend-build` |
| 프론트를 포함한 JAR | `make build` |
| Docker 관리 | `make docker-status` / `make docker-stop` / `make docker-down` |

## 변경과 검증

- 작업 브랜치·연결 이슈·기존 변경을 확인하고 이슈 단위로 구현합니다.
- 백엔드 Java는 build·테스트, 프론트엔드 코드는 check와 변경 범위에 맞는 build를 확인합니다.
- 문서만 변경하면 링크·형식·diff를 검증합니다. Markdown 변경만 있는 경우 앱 CI는 생략합니다.
- 구현·로컬 검사·커밋·PR·CI·병합은 서로 구분해 보고하며, 외부 작업은 요청받은 범위에서 수행합니다.
