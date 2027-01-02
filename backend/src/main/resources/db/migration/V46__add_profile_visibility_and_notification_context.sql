-- 기존 회원과 신규 회원 모두 항목별로 직접 공개를 선택한다.
ALTER TABLE users
    ADD COLUMN age_visible BIT(1) NOT NULL DEFAULT b'0',
    ADD COLUMN gender_visible BIT(1) NOT NULL DEFAULT b'0';

-- 기존 알림과 모집글에 연결되지 않은 알림은 제목이 없다.
ALTER TABLE notification ADD COLUMN context TEXT NULL;
