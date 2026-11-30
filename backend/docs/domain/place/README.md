# 장소 (`place`)

TourAPI 장소 검색과 여행에 담을 장소의 저장·재사용을 담당합니다. 여행별 일차·메모·추가 권한은 Trip이 관리합니다.

## 라우터

| 메서드 | 경로 | 인증·검증 | 역할 |
| --- | --- | --- | --- |
| `GET` | `/api/places` | Bearer | 키워드·분류·페이지로 TourAPI 장소 검색 |

여행에 장소를 추가하는 API는 [Trip](../trip/README.md)의 `/places`, `/custom-places`를 사용합니다. Place를 직접 생성하는 공개 API는 없습니다.

## 정책

### 검색

- `query`는 앞뒤 공백 제거 후 1~100자이며 필수입니다. `category`는 생략하면 전체 분류, `page`는 기본 1·최소 1입니다.
- 검색 요청마다 TourAPI를 호출하며 검색 결과를 DB에 저장하지 않습니다. 한 페이지는 최대 20개이고 지원하지 않는 분류·축제·여행코스·좌표가 없는 항목은 제외합니다.
- hasNext는 외부 응답의 페이지·전체 개수로 계산합니다. 비정상 응답은 빈 목록으로 바꾸지 않고 외부 조회 실패로 처리합니다.
- 외부 조회 실패는 502 `PLACE_SEARCH_FAILED`, 기능 비활성화는 503 `PLACE_SEARCH_DISABLED`입니다. 서비스 키를 로그·공유 설정에 노출하지 않습니다.

### 저장과 직접 추가

- TourAPI 장소 추가 시 sourceId로 이미 저장된 TOUR 장소를 재사용합니다. 없으면 외부 상세 정보를 조회해 저장하며 없는 ID는 404 `PLACE_NOT_FOUND`입니다.
- CUSTOM 장소는 이름과 좌표로 매번 새로 생성합니다. 검색 결과에 포함하지 않고 같은 이름·위치로 합치지 않습니다.
- 이름은 앞뒤 공백 제거 후 필수·현재 UTF-16 길이 100 이하입니다. 좌표는 WGS84 위도 -90~90·경도 -180~180 범위이며 두 값 모두 필요합니다.
- 장소 저장과 여행 연결은 호출한 Trip 트랜잭션에 참여합니다. 여행별 일차·메모는 Place에 저장하지 않습니다.

## 검증

`PlaceControllerTest`, `PlaceServiceTest`, `TourApiPlaceCatalogTest`, `PlaceTest`, `PlaceNameTest`와 Trip 테스트가 입력·외부 오류·검색 필터·저장 재사용·직접 추가를 확인합니다.

## 관련 문서

- [여행 장소 관리](../trip/README.md)
- [PlaceService](../../../src/main/java/com/daebangg/sayroam/place/application/service/PlaceService.java)
- [외부 장소 조회 구현](../../../src/main/java/com/daebangg/sayroam/place/infrastructure/client/TourApiPlaceCatalog.java)
- [도메인 목록](../README.md)
