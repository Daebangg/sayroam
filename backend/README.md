# 백엔드 개발 관리

Java 21·Spring Boot·Gradle을 사용합니다. 저장소 루트에서 명령을 실행합니다.
구현 규칙과 상세 문서의 진입점은 [아키텍처](docs/architecture/README.md), 작업 절차는 [AGENTS.md](AGENTS.md)를 따릅니다.

## 개발 준비

1. Java 21·Docker·Compose를 준비합니다.
2. 루트에서 `make env-init`으로 없는 개인 설정 파일만 생성합니다. 기존 파일은 덮어쓰지 않습니다.
3. `backend/config/application-local.properties`와 `docker/.env`의 DB·Redis 설정을 맞추고 개인 서명 키를 설정합니다.
4. `make docker-up` → `make db-info` → `make db-migrate` → `make db-validate` 순으로 준비합니다.

개인 설정·실제 메일 계정·토큰·비밀값은 Git에 넣지 않습니다. 앱 실행은 개발 DB를 자동 생성·마이그레이션하지 않습니다.

## 주요 명령

| 작업 | 저장소 루트 명령 |
| --- | --- |
| 백엔드 실행 | `make backend-run` |
| 전체 빌드·테스트 | `make backend-build` |
| 테스트 | `make backend-test` |
| 컴파일 확인 | `./backend/gradlew -p backend compileJava compileTestJava` |
| DB 상태·적용·검증 | `make db-info` / `make db-migrate` / `make db-validate` |
| Docker 상태·종료 | `make docker-status` / `make docker-stop` |
| API 명세 내보내기 | `./backend/gradlew -p backend exportOpenApi -PapiDocsUrl=http://127.0.0.1:8080/v3/api-docs` |

통합 테스트는 Testcontainers의 임시 MySQL·Redis를 사용하며 Docker가 필요합니다.
프론트엔드 계약 변경이나 통합 JAR 작업은 해당 변경 범위의 검사도 함께 수행합니다.

## 변경 관리

- 이슈에 연결된 작업 브랜치에서 진행하고 요청 범위를 벗어난 변경을 섞지 않습니다.
- API·DB·설정이 바뀌면 관련 명세·마이그레이션·문서를 함께 갱신합니다.
- 커밋·push·PR·병합은 사용자에게 요청받은 범위에서만 진행합니다.
- 마무리 전에 `git diff --check`를 실행하고 실제 수행한 검증 결과를 기록합니다.
