-- 이름이 검색어로 시작하는 가게를 전국에서 찾는다.
CREATE INDEX ix_place_name ON place (name, searchable, source);
