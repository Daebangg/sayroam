package com.daebangg.sayroam.trip.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.trip.domain.error.TripErrorCode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

// 한 여행에 담긴 장소의 일차와 순서를 정한다. 일차 미정도 하나의 일차처럼 다룬다
public class Itinerary {
    // 목록 조회(TripQueryRepository.findPlaces)의 정렬과 같아야 한다
    private static final Comparator<TripPlace> VISIT_ORDER = Comparator
            .comparing(TripPlace::getVisitOrder, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(TripPlace::getId);

    private final Trip trip;
    private final List<TripPlace> places;

    public Itinerary(Trip trip, List<TripPlace> places) {
        this.trip = trip;
        this.places = List.copyOf(places);
    }

    // order는 옮긴 뒤 그 일차에서의 순서(1부터)다. 장소 수보다 크면 마지막에 놓는다
    public void move(Long tripPlaceId, Integer day, int order) {
        trip.ensurePlaceAddable(day);
        if (order < 1) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        TripPlace target = find(tripPlaceId);

        List<TripPlace> dayPlaces = findPlacesOn(day);
        dayPlaces.remove(target);
        dayPlaces.add(Math.min(order - 1, dayPlaces.size()), target);
        arrange(day, dayPlaces);
    }

    public TripPlace find(Long tripPlaceId) {
        return places.stream()
                .filter(place -> place.getId().equals(tripPlaceId))
                .findFirst()
                .orElseThrow(() -> new BusinessException(TripErrorCode.TRIP_PLACE_NOT_FOUND));
    }

    private List<TripPlace> findPlacesOn(Integer day) {
        return places.stream()
                .filter(place -> place.isOn(day))
                .sorted(VISIT_ORDER)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private void arrange(Integer day, List<TripPlace> dayPlaces) {
        for (int i = 0; i < dayPlaces.size(); i++) {
            dayPlaces.get(i).placeAt(day, i + 1);
        }
    }
}
