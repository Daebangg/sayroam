-- 얼마나 널리 알려진 곳인지. 장소 데이터와 함께 적재하며 모르는 곳은 0이다.
ALTER TABLE place
    ADD COLUMN popularity INT NOT NULL DEFAULT 0;
