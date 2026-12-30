# 가게 데이터 적재

[장소 데이터](../places/README.md)를 만들 때 쓰는 `store` 테이블을 [소상공인시장진흥공단 상가(상권)정보](https://www.data.go.kr/data/15083033/fileData.do) CSV로 채웁니다. 새 자료가 나오면 같은 방법으로 통째로 교체합니다. 회원이 이미 담은 가게는 `place`에 복사되어 있어 영향을 받지 않습니다.

CSV와 DB 덤프는 용량이 커서 저장소에 올리지 않습니다. 2026년 6월 자료를 기준으로 만들었으며, 컬럼 순서나 지역·업종 코드가 바뀌면 SQL도 고쳐야 합니다.

## 준비

- Flyway V33까지 적용된 DB
- 압축을 푼 시도별 CSV 16개가 있는 폴더

## 실행 (로컬 Docker MySQL)

아래 명령은 `backend/`에서 실행합니다. `CSV_DIR`과 `DB`는 환경에 맞게 바꿉니다.

```bash
CSV_DIR="$HOME/Downloads/상가정보"
DB=sayroam
CONTAINER=sayroam-mysql-1

# 음식(I2)·숙박(I1) 행만 한 파일로 합친다
LC_ALL=C awk 'FNR>1 && /,"?I[12][0-9][0-9][0-9][0-9]"?,/' "$CSV_DIR"/*.csv > /tmp/stores.csv
docker cp /tmp/stores.csv "$CONTAINER":/var/lib/mysql-files/stores.csv
docker exec -i "$CONTAINER" sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4 "$1"' sh "$DB" < data/stores/load-store.sql
```

마지막에 분류별 가게 수가 나오면 끝난 것입니다. 중간에 오류가 나면 기존 가게는 그대로 남으며, 원인을 고친 뒤 처음부터 다시 실행하면 됩니다.

가게 수가 나오기 전에 연결만 끊겼다면 교체가 이미 끝났을 수 있습니다. `SHOW TABLES LIKE 'store%'`에 `store`만 있으면 교체가 끝난 것이고, `store_next`가 남아 있으면 교체 전이므로 다시 실행합니다.
