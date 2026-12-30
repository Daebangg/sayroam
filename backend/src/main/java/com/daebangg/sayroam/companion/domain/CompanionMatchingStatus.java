package com.daebangg.sayroam.companion.domain;

// 기존 클라이언트의 응답 계약을 유지한다. 작업 큐 종료 후에는 NOT_REQUESTED와 SKIPPED만 반환한다.
public enum CompanionMatchingStatus {
    NOT_REQUESTED, PENDING, PROCESSING, RETRY, SUCCEEDED, SKIPPED
}
