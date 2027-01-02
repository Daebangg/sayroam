-- 이전 동행 모집과 요청, 자동 매칭 이력을 제거한다. 채팅방과 알림은 독립적으로 보존한다.
DROP TABLE companion_discovery, companion_matching_job, companion_request, companion_search;
