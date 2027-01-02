package com.daebangg.sayroam.room.domain;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

class RoomTest {
    static Stream<Room> rooms() {
        return Stream.of(Room.createForTrip(), Room.createForRecruitment());
    }

    @ParameterizedTest
    @MethodSource("rooms")
    void newRoomAllowsMessages(Room room) {
        assertThat(room.getStatus()).isEqualTo(RoomStatus.ACTIVE);
        assertThatCode(room::ensureWritable).doesNotThrowAnyException();
    }
}
