-- 관광공사와 상가 데이터를 place에 모아 한 번에 검색할 수 있게 한다. 데이터는 마이그레이션이 아니라 별도로 적재한다.
-- 회원이 직접 추가한 장소가 다른 회원의 검색에 나오지 않도록 searchable의 기본값은 제외(FALSE)로 둔다.
-- image_license는 공공누리 유형(Type1, Type3 등)이며 사진이 없으면 NULL이다.
ALTER TABLE place
    ADD COLUMN searchable BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN search_text VARCHAR(500) NULL,
    ADD COLUMN image_url VARCHAR(255) NULL,
    ADD COLUMN thumbnail_url VARCHAR(255) NULL,
    ADD COLUMN image_license VARCHAR(10) NULL;
