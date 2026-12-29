package com.daebangg.sayroam.trip.domain;

import com.daebangg.sayroam.common.domain.TravelPeriod;
import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.trip.domain.error.TripErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ItineraryTest {
    private static final Integer UNSCHEDULED = null;

    private final Trip trip = new Trip(1L, 4L,
            new TravelPeriod(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4)), "제주 여행");

    @Test
    void 같은_일차_안에서_앞으로_옮긴다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        TripPlace c = place(3L, 1);
        Itinerary itinerary = itineraryOf(a, b, c);

        // when
        itinerary.move(3L, 1, 1);

        // then
        assertThat(sortedOn(1, a, b, c)).containsExactly(c, a, b);
    }

    @Test
    void 같은_일차_안에서_뒤로_옮긴다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        TripPlace c = place(3L, 1);
        Itinerary itinerary = itineraryOf(a, b, c);

        // when
        itinerary.move(1L, 1, 3);

        // then
        assertThat(sortedOn(1, a, b, c)).containsExactly(b, c, a);
    }

    @Test
    void 지금과_같은_일차와_순서면_바뀌지_않는다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        TripPlace c = place(3L, 1);
        Itinerary itinerary = itineraryOf(a, b, c);

        // when
        itinerary.move(2L, 1, 2);

        // then
        assertThat(sortedOn(1, a, b, c)).containsExactly(a, b, c);
    }

    @Test
    void 다른_일차의_장소_사이에_끼워_넣는다() {
        // given
        TripPlace moved = place(1L, 1);
        TripPlace remaining = place(2L, 1);
        TripPlace a = place(3L, 2);
        TripPlace b = place(4L, 2);
        Itinerary itinerary = itineraryOf(moved, remaining, a, b);

        // when
        itinerary.move(1L, 2, 2);

        // then
        assertThat(sortedOn(1, moved, remaining, a, b)).containsExactly(remaining);
        assertThat(sortedOn(2, moved, remaining, a, b)).containsExactly(a, moved, b);
        assertThat(b.getVisitOrder()).isEqualTo(3);
    }

    @Test
    void 장소가_없는_일차로_옮긴다() {
        // given
        TripPlace moved = place(1L, 1);
        Itinerary itinerary = itineraryOf(moved);

        // when
        itinerary.move(1L, 3, 1);

        // then
        assertThat(sortedOn(3, moved)).containsExactly(moved);
        assertThat(moved.getVisitOrder()).isEqualTo(1);
    }

    @Test
    void 일차가_정해진_장소를_일차_미정으로_옮긴다() {
        // given
        TripPlace moved = place(1L, 1);
        TripPlace unscheduled = place(2L, UNSCHEDULED);
        Itinerary itinerary = itineraryOf(moved, unscheduled);

        // when
        itinerary.move(1L, UNSCHEDULED, 1);

        // then
        assertThat(sortedOn(UNSCHEDULED, moved, unscheduled)).containsExactly(moved, unscheduled);
    }

    @Test
    void 일차_미정_장소를_특정_일차로_옮긴다() {
        // given
        TripPlace scheduled = place(1L, 1);
        TripPlace moved = place(2L, UNSCHEDULED);
        Itinerary itinerary = itineraryOf(scheduled, moved);

        // when
        itinerary.move(2L, 1, 1);

        // then
        assertThat(sortedOn(1, scheduled, moved)).containsExactly(moved, scheduled);
    }

    @Test
    void 순서가_1보다_작으면_거부하고_일차와_순서를_유지한다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        Itinerary itinerary = itineraryOf(a, b);

        // when & then
        assertThatThrownBy(() -> itinerary.move(2L, 1, 0))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(CommonErrorCode.INVALID_INPUT));
        assertThat(sortedOn(1, a, b)).containsExactly(a, b);
    }

    @Test
    void 순서가_장소_수보다_크면_마지막에_놓는다() {
        // given
        TripPlace moved = place(1L, 1);
        TripPlace a = place(2L, 2);
        TripPlace b = place(3L, 2);
        Itinerary itinerary = itineraryOf(moved, a, b);

        // when
        itinerary.move(1L, 2, 99);

        // then
        assertThat(sortedOn(2, moved, a, b)).containsExactly(a, b, moved);
    }

    @Test
    void 순서를_정한_적_없는_장소는_추가한_순서로_놓고_옮긴다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        TripPlace c = place(3L, 1);
        Itinerary itinerary = new Itinerary(trip, List.of(c, a, b));

        // when
        itinerary.move(3L, 1, 2);

        // then
        assertThat(sortedOn(1, a, b, c)).containsExactly(a, c, b);
    }

    @Test
    void 순서를_정한_뒤에_추가한_장소는_마지막에_있는_것으로_본다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        TripPlace added = place(3L, 1);
        a.placeAt(1, 2);
        b.placeAt(1, 1);
        TripPlace moved = place(4L, 2);
        Itinerary itinerary = new Itinerary(trip, List.of(a, b, added, moved));

        // when
        itinerary.move(4L, 1, 3);

        // then
        assertThat(sortedOn(1, a, b, added, moved)).containsExactly(b, a, moved, added);
    }

    @Test
    void 장소가_빠져_순번이_비어_있어도_보이는_순서대로_끼워_넣는다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        a.placeAt(1, 2);
        b.placeAt(1, 5);
        TripPlace moved = place(3L, 2);
        Itinerary itinerary = new Itinerary(trip, List.of(a, b, moved));

        // when
        itinerary.move(3L, 1, 2);

        // then
        assertThat(sortedOn(1, a, b, moved)).containsExactly(a, moved, b);
    }

    @Test
    void 여행_기간을_벗어난_일차로_옮기면_거부하고_일차와_순서를_유지한다() {
        // given
        TripPlace a = place(1L, 1);
        TripPlace b = place(2L, 1);
        Itinerary itinerary = itineraryOf(a, b);

        // when & then
        assertThatThrownBy(() -> itinerary.move(1L, 5, 1))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(TripErrorCode.TRIP_DAY_OUT_OF_RANGE));
        assertThat(sortedOn(1, a, b)).containsExactly(a, b);
    }

    @Test
    void 일정에_없는_장소를_옮기면_거부한다() {
        // given
        Itinerary itinerary = itineraryOf(place(1L, 1));

        // when & then
        assertThatThrownBy(() -> itinerary.move(99L, 1, 1))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(TripErrorCode.TRIP_PLACE_NOT_FOUND));
    }

    // 일차마다 나열한 순서대로 순번이 매겨진 일정을 만든다
    private Itinerary itineraryOf(TripPlace... places) {
        for (Integer day : new Integer[]{UNSCHEDULED, 1, 2, 3, 4}) {
            int order = 1;
            for (TripPlace place : places) {
                if (place.isOn(day)) {
                    place.placeAt(day, order++);
                }
            }
        }
        return new Itinerary(trip, List.of(places));
    }

    private TripPlace place(Long id, Integer day) {
        TripPlace place = new TripPlace(trip, 10L, 1L, day, null);
        ReflectionTestUtils.setField(place, "id", id);
        return place;
    }

    private List<TripPlace> sortedOn(Integer day, TripPlace... places) {
        return Stream.of(places)
                .filter(place -> place.isOn(day))
                .sorted(Comparator.comparing(TripPlace::getVisitOrder))
                .toList();
    }
}
