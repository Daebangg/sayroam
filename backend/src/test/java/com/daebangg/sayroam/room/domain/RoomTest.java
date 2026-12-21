package com.daebangg.sayroam.room.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.room.domain.error.RoomErrorCode;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoomTest {
    static Stream<Room> rooms() {
        return Stream.of(Room.createForTrip(), Room.createForCompanion());
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void newRoomAllowsMessages(Room room) {
        assertThat(room.getStatus()).isEqualTo(RoomStatus.ACTIVE);
        assertThatCode(room::ensureWritable).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void closingTwicePreservesTypeAndPreventsWriting(Room room) {
        RoomType type = room.getType();
        room.close();
        room.close();

        assertThat(room.getType()).isEqualTo(type);
        assertThat(room.getStatus()).isEqualTo(RoomStatus.CLOSED);
        assertThatThrownBy(room::ensureWritable).isInstanceOfSatisfying(BusinessException.class,
                error -> assertThat(error.getErrorCode()).isEqualTo(RoomErrorCode.ROOM_CLOSED));
    }
}
