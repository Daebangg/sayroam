# 정산 (`settlement`)

현재 지출·분담의 영속 모델만 구현되어 있습니다. 지출 등록·조회·정산 계산을 실행하는 Service·Repository·Controller는 아직 없습니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| — | — | — | 공개 API 미구현 |

## 정책

### 현재 모델

- Expense는 여행 ID·결제자 ID·등록자 ID·제목·금액·분담 유형·지출 시각을 저장합니다. 결제자와 등록자는 별도 값입니다.
- SplitType은 EQUAL·CUSTOM입니다. 유형 값이 있다는 사실이 균등 분배 계산이나 사용자별 정산 기능의 구현을 의미하지는 않습니다.
- ExpenseShare는 지출과 같은 생명주기로 함께 저장·삭제합니다. 분담 생성은 `Expense.addShare`를 거칩니다.
- 지출·회원 조합은 DB에서 유일합니다. Money는 원 단위 Long이며 null·음수를 거절하고 0을 허용합니다.

### 미구현 범위

지출 등록 권한, 분담 합계·나머지 배분, 송금·정산 완료, 지출 수정·삭제와 API 오류 계약은 구현되지 않았습니다.
제목의 DB 길이 제약을 엔티티 검증이 완료된 것으로 취급하지 않습니다. 기능 구현 시 해당 도메인 규칙을 함께 확정해야 합니다.

## 검증

현재 확인 범위는 Money의 값 검증과 엔티티 매핑입니다. 공개 정산 API나 계산 흐름에 대한 검증 완료를 주장하지 않습니다.

## 관련 문서

- [Expense·ExpenseShare](../../../src/main/java/com/daebangg/sayroam/settlement/domain/)
- [Money](../../../src/main/java/com/daebangg/sayroam/common/domain/Money.java)
- [여행](../trip/README.md)
- [도메인 목록](../README.md)
