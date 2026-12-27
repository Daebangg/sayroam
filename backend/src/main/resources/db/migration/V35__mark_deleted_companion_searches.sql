-- 신청 및 채팅 이력의 참조는 유지하고 내 모집에서 삭제한 글을 제외한다.
ALTER TABLE companion_search ADD COLUMN deleted BOOLEAN NOT NULL DEFAULT FALSE;
