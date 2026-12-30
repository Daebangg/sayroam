# 장소 데이터 적재

관광공사의 전국 장소와 `store` 테이블의 가게(음식점·숙박)를 합쳐 `place`에 넣습니다. 새 자료가 나오면 같은 방법으로 다시 실행합니다. 매일 자동으로 갱신하지 않으므로, 다시 넣기 전까지는 새로 생기거나 없어진 장소가 반영되지 않습니다.

여행에 담는 장소는 모두 여기서 찾습니다. 찾는 순서와 조건은 [장소 검색 정책](../../docs/domain/place/README.md#검색)을 따릅니다.

CSV는 용량(약 220MB)이 커서 저장소에 올리지 않습니다. 2026년 12월 관광공사 자료와 2026년 6월 상가 자료를 기준으로 만들었습니다.

## 넣는 규칙

- `source`와 `source_id`가 같은 장소가 있으면 고치고, 없으면 추가합니다. `id`가 바뀌지 않아 기존 일정이 그대로 유지되며, 일정에 담긴 장소의 이름·주소·좌표도 최신 정보로 바뀝니다.
- CSV에 없는 장소는 지우지 않고 `searchable`만 끕니다. 회원이 직접 추가한 장소(`CUSTOM`)는 건드리지 않으며 `searchable`은 항상 꺼져 있습니다.
- 축제공연행사·여행코스, 장소 ID나 좌표가 없는 항목, 좌표가 한국 밖인 항목은 뺍니다.
- 이름이 같은 장소 중 50m 안에 있거나, 200m 안에 있고 도로명주소까지 같으면 같은 장소로 봅니다. 이름이 다르면 주소가 같아도 합치지 않습니다. 같은 건물의 다른 가게일 수 있기 때문입니다. 사진이 있는 관광공사 쪽을 남기고 가게는 `searchable`을 끕니다. 가게의 동 이름과 업종은 관광공사 쪽 `search_text`에 옮겨 그대로 검색되게 합니다.
- CSV의 `duplicate_of`는 어느 관광공사 장소와 겹쳐 숨겼는지 확인하는 용도이며 DB에 넣지 않습니다.

## 준비

- Flyway V34까지 적용된 DB. 검색하려면 유명도 열과 인덱스를 만드는 V36~V38도 필요합니다. 모두 적용 중에도 `place`에 저장할 수 있습니다.
- [가게 데이터 적재](../stores/README.md)를 마친 `store` 테이블
- Python 3과 TourAPI 일반 인증키(Decoding). 전체를 받는 데 6번 호출합니다.

이미 만든 CSV를 전달받았다면 1번을 건너뛰고 2번부터 실행합니다.

## 실행 (로컬 Docker MySQL)

아래 명령은 `backend/`에서 실행합니다. `DB`와 `CONTAINER`는 환경에 맞게 바꿉니다.

```bash
DB=sayroam
CONTAINER=sayroam-mysql-1

# 1. CSV 만들기. 실패하면 이전 CSV가 남아 있을 수 있으므로 2번을 실행하지 않는다. 인증키는 명령 기록에 남지 않게 입력받는다
docker exec -i "$CONTAINER" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 --batch --quick "$1"' sh "$DB" <<< 'SELECT * FROM store' > /tmp/stores.tsv &&
printf 'TourAPI 인증키: ' && read -rs APP_PLACE_TOUR_API_SERVICE_KEY && export APP_PLACE_TOUR_API_SERVICE_KEY &&
python3 data/places/build-places.py /tmp/stores.tsv /tmp/places.csv

# 2. place에 넣기
docker cp /tmp/places.csv "$CONTAINER":/var/lib/mysql-files/places.csv &&
docker exec -i "$CONTAINER" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 "$1"' sh "$DB" < data/places/load-places.sql
```

1번은 `관광공사 …개, 가게 …개`가 나오면 성공입니다. 이 줄을 확인한 뒤 2번을 실행합니다.

로컬에서 약 92만 개를 넣는 데 9분쯤 걸렸습니다. 검색 인덱스가 없을 때 잰 시간입니다. 인덱스가 있으면 한 줄 넣을 때마다 인덱스도 고쳐야 하므로, **장소가 없는 새 DB는 V34까지만 적용하고 데이터를 넣은 뒤 나머지를 적용합니다.** 넣는 동안에는 여행에 장소를 담는 요청이 기다리거나 실패할 수 있으므로, 운영 DB에는 사용자가 적은 시간에 실행합니다.

마지막에 출처별 장소 수가 나오면 끝난 것입니다. 저장을 확정(`COMMIT`)하기 전에 오류가 나면 기존 장소는 바뀌지 않습니다. 확정한 뒤에 오류가 나거나 연결이 끊기면 이미 반영되었을 수 있으므로 `SELECT source, searchable, COUNT(*) FROM place GROUP BY source, searchable`로 확인합니다. 어느 쪽이든 원인을 고친 뒤 다시 실행해도 중복 저장되지 않습니다.

`ck_place_not_shrunk` 오류는 관광공사나 가게 한쪽이 빠졌거나, 지금 검색되는 개수의 80%보다 적어 멈춘 것입니다. CSV가 온전한지 확인합니다.

## 유명도 넣기

`popularity.csv`는 관광공사 장소의 유명도입니다. 그 이름을 쓰는 가게 수와 위키데이터에 등록된 언어 수 중 큰 값이며, 목록에 없는 장소는 0입니다. 장소를 넣고 Flyway를 V38까지 적용한 뒤 실행합니다. `DB`와 `CONTAINER`는 위와 같습니다.

```bash
docker cp data/places/popularity.csv "$CONTAINER":/var/lib/mysql-files/popularity.csv &&
docker exec -i "$CONTAINER" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 "$1"' sh "$DB" < data/places/load-popularity.sql
```

`places_with_popularity`에 4,000 안팎의 숫자가 나오면 끝난 것입니다. 장소나 유명도를 새로 넣으면 **서버를 다시 켜야** 검색에 반영됩니다.

## 지역 표 다시 만들기

검색어의 지역을 찾는 `src/main/resources/place/regions.tsv`는 장소의 주소로 만듭니다. 행정구역이 바뀐 자료를 넣었을 때만 다시 만듭니다.

```bash
docker exec "$CONTAINER" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 -N -e "SELECT address, latitude, longitude FROM place WHERE searchable AND address IS NOT NULL" "$1"' sh "$DB" > /tmp/addresses.tsv &&
python3 data/places/build-regions.py /tmp/addresses.tsv src/main/resources/place/regions.tsv
```
