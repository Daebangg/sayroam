-- 기존 동행 검색과 독립된 모집글. 방장 한 명은 member_count에만 포함한다.
CREATE TABLE recruitment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    host_id BIGINT NOT NULL,
    destination_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    capacity INT NOT NULL,
    member_count INT NOT NULL DEFAULT 1,
    preferred_min_age INT,
    preferred_max_age INT,
    preferred_gender ENUM('MALE', 'FEMALE'),
    title TEXT NOT NULL,
    description TEXT NOT NULL,
    style_planning INT NOT NULL,
    style_daily_pace INT NOT NULL,
    style_time_together INT NOT NULL,
    style_spending INT NOT NULL,
    trip_id BIGINT,
    deleted BIT NOT NULL DEFAULT 0,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_recruitment_trip UNIQUE (trip_id),
    CONSTRAINT fk_recruitment_host FOREIGN KEY (host_id) REFERENCES users (id),
    CONSTRAINT fk_recruitment_destination FOREIGN KEY (destination_id) REFERENCES destination (id),
    CONSTRAINT fk_recruitment_trip FOREIGN KEY (trip_id) REFERENCES trip (id),
    CONSTRAINT chk_recruitment_period CHECK (start_date <= end_date),
    CONSTRAINT chk_recruitment_capacity CHECK (capacity >= 2 AND member_count BETWEEN 1 AND capacity),
    CONSTRAINT chk_recruitment_age CHECK (
        (preferred_min_age IS NULL OR preferred_min_age >= 0)
        AND (preferred_max_age IS NULL OR preferred_max_age >= 0)
        AND (preferred_min_age IS NULL OR preferred_max_age IS NULL OR preferred_min_age <= preferred_max_age)
    ),
    CONSTRAINT chk_recruitment_style CHECK (
        style_planning BETWEEN 1 AND 5 AND style_daily_pace BETWEEN 1 AND 5
        AND style_time_together BETWEEN 1 AND 5 AND style_spending BETWEEN 1 AND 5
    ),
    INDEX ix_recruitment_list (deleted, id),
    INDEX ix_recruitment_host (host_id, deleted, id),
    INDEX ix_recruitment_destination (destination_id, deleted, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE recruitment_member (
    id BIGINT NOT NULL AUTO_INCREMENT,
    recruitment_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status ENUM('JOINED', 'LEFT', 'REMOVED') NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_recruitment_member UNIQUE (recruitment_id, user_id),
    CONSTRAINT fk_recruitment_member_post FOREIGN KEY (recruitment_id) REFERENCES recruitment (id),
    CONSTRAINT fk_recruitment_member_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX ix_recruitment_member_joined (user_id, status, recruitment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 신청 전부터 모집글과 문의자별 대화방을 식별한다. 채팅 참여 여부는 room_member가 관리한다.
CREATE TABLE recruitment_chat (
    room_id BIGINT NOT NULL,
    recruitment_id BIGINT NOT NULL,
    guest_id BIGINT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (room_id),
    CONSTRAINT uk_recruitment_chat_guest UNIQUE (recruitment_id, guest_id),
    CONSTRAINT fk_recruitment_chat_room FOREIGN KEY (room_id) REFERENCES room (id),
    CONSTRAINT fk_recruitment_chat_post FOREIGN KEY (recruitment_id) REFERENCES recruitment (id),
    CONSTRAINT fk_recruitment_chat_guest FOREIGN KEY (guest_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 재신청 이력은 보존하고 한 대화방에서 대기 중인 신청은 하나만 허용한다.
CREATE TABLE recruitment_application (
    id BIGINT NOT NULL AUTO_INCREMENT,
    room_id BIGINT NOT NULL,
    status ENUM('PENDING', 'WITHDRAWN', 'ACCEPTED', 'REJECTED', 'CONDITIONS_CHANGED', 'CLOSED', 'EXPIRED') NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    pending_room_id BIGINT GENERATED ALWAYS AS (IF(status = 'PENDING', room_id, NULL)) STORED,
    PRIMARY KEY (id),
    CONSTRAINT uk_recruitment_pending_room UNIQUE (pending_room_id),
    CONSTRAINT fk_recruitment_application_chat FOREIGN KEY (room_id) REFERENCES recruitment_chat (room_id),
    INDEX ix_recruitment_application_status (room_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
