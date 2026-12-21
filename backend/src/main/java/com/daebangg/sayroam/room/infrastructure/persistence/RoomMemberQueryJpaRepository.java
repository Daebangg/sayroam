package com.daebangg.sayroam.room.infrastructure.persistence;

import com.daebangg.sayroam.room.application.dto.RoomMemberProfileResult;
import com.daebangg.sayroam.room.application.dto.RoomSummaryResult;
import com.daebangg.sayroam.room.application.port.out.RoomMemberQueryRepository;
import com.daebangg.sayroam.room.domain.RoomMember;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RoomMemberQueryJpaRepository extends RoomMemberQueryRepository, Repository<RoomMember, Long> {
    @Override
    @Query("""
            select new com.daebangg.sayroam.room.application.dto.RoomSummaryResult(
                r.id, r.type, r.status, t.title, u.nickname, u.profileImageUrl, latest.content, latest.createdAt,
                (select count(msg.id) from ChatMessage msg
                 where msg.roomId = r.id and msg.createdAt >= me.joinedAt
                   and msg.id > coalesce(me.lastReadMessageId, 0) and msg.senderId <> me.userId))
            from RoomMember me
            join me.room r
            left join Trip t on t.roomId = r.id and r.type = TRIP
            left join RoomMember other on other.room = r and r.type = COMPANION and other.userId <> me.userId
            left join User u on u.id = other.userId
            left join ChatMessage latest on latest.id = (
                select max(m.id) from ChatMessage m where m.roomId = r.id and m.createdAt >= me.joinedAt)
            where me.userId = :userId and me.status = JOINED
            order by latest.createdAt desc nulls last,
                     case when latest.id is null then me.joinedAt end desc, r.id desc
            """)
    List<RoomSummaryResult> findJoinedRoomSummaries(@Param("userId") Long userId);

    @Override
    @Query("""
            select new com.daebangg.sayroam.room.application.dto.RoomMemberProfileResult(
                       m.userId, u.nickname, u.profileImageUrl, m.status)
            from RoomMember m
            join User u on u.id = m.userId
            where m.room.id = :roomId
            """)
    List<RoomMemberProfileResult> findProfiles(@Param("roomId") Long roomId);

    @Override
    @Query("""
            select m.userId
            from RoomMember m
            where m.room.id = :roomId
                and m.status = com.daebangg.sayroam.room.domain.RoomMemberStatus.JOINED
            """)
    List<Long> findJoinedUserIds(@Param("roomId") Long roomId);

    @Override
    @Query("""
            select m.room.id
            from RoomMember m
            where m.userId = :userId
            """)
    List<Long> findRoomIdsByUserId(@Param("userId") Long userId);
}
