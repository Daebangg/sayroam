-- 소상공인시장진흥공단 상가(상권)정보의 음식점·숙박을 검색용으로 둔다.
-- 새 자료가 나오면 통째로 교체하므로 다른 테이블이 참조하지 않는다. 회원이 여행에 담은 가게는 place에 복사한다.
-- 교체해도 같은 가게를 가리키도록 원본의 상가업소번호를 그대로 기본 키로 쓴다. 데이터는 마이그레이션이 아니라 별도로 적재한다.
-- search_text는 이름·지역·업종을 이어 붙인 검색 전용 값이며, 띄어쓰기 없는 한국어도 일부만으로 찾도록 ngram으로 나눈다.
-- 이름이 최대 세 번 들어가므로 이름(100자)보다 훨씬 길게 둔다. 가장 긴 조합도 475자다.
-- 기본 불용어(a, i 등)가 든 영어 조각을 버리면 cafe가 fe로만 검색되므로 색인을 만들 때 끈다.
SET SESSION innodb_ft_enable_stopword = OFF;

CREATE TABLE store (
    id VARCHAR(20) NOT NULL,
    name VARCHAR(100) NOT NULL,
    category ENUM('RESTAURANT', 'LODGING') NOT NULL,
    industry_code VARCHAR(6) NOT NULL,
    address VARCHAR(255) NOT NULL,
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    search_text VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    FULLTEXT KEY ft_store_search_text (search_text) WITH PARSER ngram
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET SESSION innodb_ft_enable_stopword = DEFAULT;

-- 가게(STORE)도 TOUR처럼 원본 ID·분류·원본 분류 코드가 모두 있어야 한다.
ALTER TABLE place
    DROP CHECK ck_place_source_reference,
    MODIFY source ENUM('TOUR', 'CUSTOM', 'STORE') NOT NULL,
    ADD CONSTRAINT ck_place_source_reference CHECK (
        (source IN ('TOUR', 'STORE')
            AND source_id IS NOT NULL AND category IS NOT NULL AND source_category_code IS NOT NULL)
        OR (source = 'CUSTOM' AND source_id IS NULL)
    );
