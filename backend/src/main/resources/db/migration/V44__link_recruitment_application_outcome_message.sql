-- 기존 신청 및 퇴장으로 결과 메시지가 발송되지 않은 신청은 NULL을 유지한다.
ALTER TABLE recruitment_application
    ADD COLUMN outcome_message_id BIGINT NULL,
    ADD CONSTRAINT uk_recruitment_application_outcome UNIQUE (outcome_message_id),
    ADD CONSTRAINT fk_recruitment_application_outcome FOREIGN KEY (outcome_message_id) REFERENCES chat_message (id);
