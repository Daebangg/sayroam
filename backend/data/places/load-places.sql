-- build-places.py로 만든 CSV를 place에 넣는다. 실행 방법은 README.md를 따른다.
-- 일정이 place를 참조하므로 지우지 않는다. 있으면 고치고, 없으면 추가하고, CSV에 없으면 검색에서만 뺀다.
DROP TABLE IF EXISTS place_load;

CREATE TABLE place_load (
    source ENUM('TOUR', 'STORE') NOT NULL,
    source_id VARCHAR(40) NOT NULL,
    name VARCHAR(100) NOT NULL,
    category ENUM('ATTRACTION', 'CULTURE', 'ACTIVITY', 'LODGING', 'SHOPPING', 'RESTAURANT') NOT NULL,
    source_category_code VARCHAR(20) NOT NULL,
    address VARCHAR(255),
    latitude DECIMAL(10,7) NOT NULL,
    longitude DECIMAL(10,7) NOT NULL,
    searchable BOOLEAN NOT NULL,
    search_text VARCHAR(500) NOT NULL,
    image_url VARCHAR(255),
    thumbnail_url VARCHAR(255),
    image_license VARCHAR(10),
    PRIMARY KEY (source, source_id)
) DEFAULT CHARSET = utf8mb4;

-- @x는 쓰지 않는 컬럼(duplicate_of)
LOAD DATA INFILE '/var/lib/mysql-files/places.csv'
INTO TABLE place_load CHARACTER SET utf8mb4
FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY ''
LINES TERMINATED BY '\r\n'
IGNORE 1 LINES
(source, source_id, name, category, source_category_code, @address, latitude, longitude, searchable, search_text,
 @image_url, @thumbnail_url, @image_license, @x)
SET address = NULLIF(@address, ''),
    image_url = NULLIF(@image_url, ''),
    thumbnail_url = NULLIF(@thumbnail_url, ''),
    image_license = NULLIF(@image_license, '');

-- 한쪽이 통째로 빠졌거나 지금 검색되는 개수의 80%보다 적으면 여기서 멈춰 기존 데이터를 지킨다
CREATE TEMPORARY TABLE place_load_check (
    loaded INT NOT NULL,
    current_count INT NOT NULL,
    CONSTRAINT ck_place_not_shrunk CHECK (loaded > 0 AND loaded >= current_count * 0.8)
);
INSERT INTO place_load_check
SELECT (SELECT COUNT(*) FROM place_load WHERE source = s.source AND searchable),
       (SELECT COUNT(*) FROM place WHERE source = s.source AND searchable)
FROM (SELECT 'TOUR' AS source UNION ALL SELECT 'STORE') s;

-- JPA 감사 시각과 같이 UTC로 저장한다
START TRANSACTION;

INSERT INTO place (source, source_id, name, category, source_category_code, address, latitude, longitude,
                   searchable, search_text, image_url, thumbnail_url, image_license, created_at, updated_at)
SELECT source, source_id, name, category, source_category_code, address, latitude, longitude,
       searchable, search_text, image_url, thumbnail_url, image_license, UTC_TIMESTAMP(6), UTC_TIMESTAMP(6)
FROM place_load l
ON DUPLICATE KEY UPDATE
    name = l.name, category = l.category, source_category_code = l.source_category_code, address = l.address,
    latitude = l.latitude, longitude = l.longitude, searchable = l.searchable, search_text = l.search_text,
    image_url = l.image_url, thumbnail_url = l.thumbnail_url, image_license = l.image_license,
    updated_at = UTC_TIMESTAMP(6);

UPDATE place p
LEFT JOIN place_load l ON l.source = p.source AND l.source_id = p.source_id
SET p.searchable = FALSE, p.updated_at = UTC_TIMESTAMP(6)
WHERE p.searchable AND l.source_id IS NULL;

COMMIT;

DROP TABLE place_load;

SELECT source, searchable, COUNT(*) FROM place GROUP BY source, searchable;
