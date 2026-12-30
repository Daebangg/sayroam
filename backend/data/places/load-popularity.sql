-- popularity.csv를 place에 넣는다. 실행 방법은 README.md를 따른다.
CREATE TEMPORARY TABLE popularity_load (
    source_id VARCHAR(40) NOT NULL PRIMARY KEY,
    popularity INT NOT NULL
) DEFAULT CHARSET = utf8mb4;

LOAD DATA INFILE '/var/lib/mysql-files/popularity.csv'
INTO TABLE popularity_load CHARACTER SET utf8mb4
FIELDS TERMINATED BY ',' LINES TERMINATED BY '\n'
IGNORE 1 LINES
(source_id, popularity);

-- 목록에서 빠진 장소는 0으로 되돌린다
UPDATE place p
LEFT JOIN popularity_load l ON l.source_id = p.source_id
SET p.popularity = COALESCE(l.popularity, 0)
WHERE p.source = 'TOUR';

SELECT COUNT(*) AS places_with_popularity FROM place WHERE popularity > 0;
