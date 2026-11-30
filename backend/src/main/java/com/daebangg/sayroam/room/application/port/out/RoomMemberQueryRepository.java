package com.daebangg.sayroam.room.application.port.out;

import com.daebangg.sayroam.room.application.dto.RoomMemberProfileResult;

import java.util.List;

public interface RoomMemberQueryRepository {
    List<RoomMemberProfileResult> findProfiles(Long roomId);

    List<Long> findJoinedUserIds(Long roomId);

    List<Long> findRoomIdsByUserId(Long userId);
}
