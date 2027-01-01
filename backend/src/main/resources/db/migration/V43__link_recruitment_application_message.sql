-- 기존 신청은 연결한 채팅 메시지가 없으므로 NULL을 유지한다.
ALTER TABLE recruitment_application
    ADD COLUMN message_id BIGINT NULL,
    ADD CONSTRAINT uk_recruitment_application_message UNIQUE (message_id),
    ADD CONSTRAINT fk_recruitment_application_message FOREIGN KEY (message_id) REFERENCES chat_message (id);
