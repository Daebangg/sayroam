-- 상가(상권)정보 CSV의 음식점·숙박으로 store를 통째로 교체한다. 실행 방법은 README.md를 따른다.
-- 새 테이블을 다 채운 뒤 이름을 바꾸므로, 적재 중에도 기존 가게가 검색되고 중간에 실패하면 기존 가게가 그대로 남는다.
DROP TABLE IF EXISTS store_raw, store_next, store_old;

-- CSV에서 필요한 컬럼만 그대로 받는 작업용 테이블
CREATE TABLE store_raw (
    id VARCHAR(20), name VARCHAR(100), branch VARCHAR(100),
    industry_code VARCHAR(10), industry_name VARCHAR(50),
    sido VARCHAR(30), sigungu_code VARCHAR(10), sigungu VARCHAR(30),
    admin_dong VARCHAR(30), legal_dong VARCHAR(30),
    address VARCHAR(255), longitude VARCHAR(30), latitude VARCHAR(30)
) DEFAULT CHARSET = utf8mb4;

-- @x는 쓰지 않는 컬럼
LOAD DATA INFILE '/var/lib/mysql-files/stores.csv'
INTO TABLE store_raw CHARACTER SET utf8mb4
FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY ''
LINES TERMINATED BY '\r\n'
(id, name, branch, @x, @x, @x, @x, industry_code, industry_name, @x,
 @x, @x, sido, sigungu_code, sigungu, @x, admin_dong, @x, legal_dong, @x,
 @x, @x, @x, @x, @x, @x, @x, @x, @x, @x,
 @x, address, @x, @x, @x, @x, @x, longitude, latitude);

-- 일부 지역 파일이 빠진 채로 교체하지 않도록 16개 시도가 모두 있어야 다음으로 넘어간다
CREATE TEMPORARY TABLE store_load_check (sido_count INT, CONSTRAINT ck_all_sido_loaded CHECK (sido_count >= 16));
INSERT INTO store_load_check SELECT COUNT(DISTINCT sido) FROM store_raw;

-- 전문 검색 색인은 데이터를 다 넣은 뒤 만드는 편이 빠르다
CREATE TABLE store_next LIKE store;
ALTER TABLE store_next DROP INDEX ft_store_search_text;

-- 음식·숙박만 골라 복사하면서 검색용 문장을 만든다.
-- 구내식당(I20701)·일반 유흥 주점(I21101)·무도 유흥 주점(I21102)·기숙사/고시원(I10201)은 여행에 담을 곳이 아니라 뺀다.
-- 이름이 없거나 업종명뿐인 행도 어떤 가게인지 알 수 없어 뺀다
INSERT INTO store_next (id, name, category, industry_code, address, latitude, longitude, search_text)
SELECT id,
       TRIM(CONCAT(TRIM(name), ' ', TRIM(branch))),
       IF(industry_code LIKE 'I1%', 'LODGING', 'RESTAURANT'),
       industry_code, address,
       ROUND(CAST(latitude AS DECIMAL(20,15)), 7),
       ROUND(CAST(longitude AS DECIMAL(20,15)), 7),
       CONCAT_WS(' ', TRIM(name), NULLIF(TRIM(branch), ''),
           -- 지점명이 있으면 붙여 쓴 이름을 양쪽 순서로 넣는다 (횟집해운대, 해운대횟집)
           IF(TRIM(branch) = '', NULL, CONCAT(TRIM(name), TRIM(branch))),
           IF(TRIM(branch) = '', NULL, CONCAT(TRIM(branch), TRIM(name))),
           CASE sido
               WHEN '서울특별시' THEN '서울특별시 서울시'
               WHEN '부산광역시' THEN '부산광역시 부산시'
               WHEN '대구광역시' THEN '대구광역시 대구시'
               WHEN '인천광역시' THEN '인천광역시 인천시'
               WHEN '대전광역시' THEN '대전광역시 대전시'
               WHEN '울산광역시' THEN '울산광역시 울산시'
               WHEN '세종특별자치시' THEN '세종특별자치시 세종시'
               WHEN '제주특별자치도' THEN '제주특별자치도 제주도'
               WHEN '강원특별자치도' THEN '강원특별자치도 강원도'
               WHEN '전북특별자치도' THEN '전북특별자치도 전라북도'
               WHEN '충청북도' THEN '충청북도 충북'
               WHEN '충청남도' THEN '충청남도 충남'
               WHEN '경상북도' THEN '경상북도 경북'
               WHEN '경상남도' THEN '경상남도 경남'
               -- 통합 명칭을 그대로 넣으면 "광주"로 검색할 때 목포·여수도 나온다
               WHEN '전남광주통합특별시' THEN
                   IF(sigungu_code IN ('12210', '12240', '12270', '12300', '12330'),
                      '광주광역시 광주시', '전라남도 전남')
               ELSE sido
           END,
           NULLIF(sigungu, ''), NULLIF(legal_dong, ''),
           IF(admin_dong = legal_dong, NULL, NULLIF(admin_dong, '')),
           industry_name)
FROM store_raw
WHERE (industry_code LIKE 'I1%' OR industry_code LIKE 'I2%')
  AND industry_code NOT IN ('I20701', 'I21101', 'I21102', 'I10201')
  AND TRIM(CONCAT(TRIM(name), ' ', TRIM(branch))) NOT IN ('', '업소명없음', industry_name);

-- 이름(공백 무시)·주소·분류가 모두 같으면 상가업소번호가 가장 앞선 한 건만 남긴다
DELETE s FROM store_next s
JOIN (
    SELECT id, ROW_NUMBER() OVER (
        PARTITION BY REPLACE(name, ' ', ''), address, category ORDER BY id
    ) AS rn
    FROM store_next
) d ON d.id = s.id
WHERE d.rn > 1;

-- 기본 불용어(a, i 등)가 든 영어 조각을 버리면 cafe가 fe로만 검색되므로 색인을 만들 때 끈다
SET SESSION innodb_ft_enable_stopword = OFF;
ALTER TABLE store_next ADD FULLTEXT KEY ft_store_search_text (search_text) WITH PARSER ngram;

-- 한 번에 바꿔 검색이 비는 순간이 없게 한다
RENAME TABLE store TO store_old, store_next TO store;
DROP TABLE store_old, store_raw;

SELECT category, COUNT(*) FROM store GROUP BY category;
