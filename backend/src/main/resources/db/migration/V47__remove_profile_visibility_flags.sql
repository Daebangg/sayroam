-- 동행 프로필은 등록된 성별과 연령대만 제공하며 공개 여부는 따로 저장하지 않는다.
ALTER TABLE users
    DROP COLUMN age_visible,
    DROP COLUMN gender_visible;
