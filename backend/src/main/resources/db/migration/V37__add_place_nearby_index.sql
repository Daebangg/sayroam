-- 지도 중심과 가까운 장소를 인덱스만 읽어 찾도록 검색 조건에 쓰는 열을 모두 담는다.
CREATE INDEX ix_place_nearby ON place (latitude, longitude, searchable, category, search_text);
