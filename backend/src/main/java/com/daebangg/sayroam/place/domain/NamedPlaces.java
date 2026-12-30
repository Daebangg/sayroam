package com.daebangg.sayroam.place.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 이름으로 찾은 장소. 못 찾았는지, 너무 흔한 말인지, 한곳에 몰려 있는지 안다. */
public class NamedPlaces {
    /** 가게가 이보다 많으면 "카페"처럼 흔한 말로 보고 이름으로 찾은 결과를 쓰지 않는다. */
    public static final int MAX_STORES = 3000;
    public static final NamedPlaces NONE = new NamedPlaces(List.of(), false);

    private static final int MIN_NEIGHBORHOOD_PLACES = 5;
    // 한 칸에 전체의 1/8 이상이 있으면 몰려 있다고 본다
    private static final int GATHERED_SHARE = 8;

    private final List<Place> places;
    private final boolean tooCommon;

    private NamedPlaces(List<Place> places, boolean tooCommon) {
        this.places = places;
        this.tooCommon = tooCommon;
    }

    public static NamedPlaces of(List<Place> tours, List<Place> stores) {
        if (stores.size() > MAX_STORES) {
            return new NamedPlaces(List.of(), true);
        }
        List<Place> places = new ArrayList<>(tours);
        places.addAll(stores);
        return new NamedPlaces(List.copyOf(places), false);
    }

    /** 그 이름의 장소가 없는지. 흔한 말은 장소가 많아서 비운 것이므로 없는 것이 아니다. */
    public boolean isNone() {
        return places.isEmpty() && !tooCommon;
    }

    public List<Place> places() {
        return places;
    }

    List<Place> ofKind(SearchKind kind) {
        return places.stream().filter(kind::matches).toList();
    }

    /** "홍대"처럼 그 이름의 장소가 한 동네에 여럿 모여 있는지 */
    boolean isNeighborhoodName() {
        return findGathered(null).size() >= MIN_NEIGHBORHOOD_PLACES;
    }

    /** 장소가 몰려 있는 자리. region이 있으면 그 지역 안에서만 찾는다. */
    public Optional<Coordinate> gatheringSpot(Region region) {
        List<Place> gathered = findGathered(region);
        return gathered.isEmpty() ? Optional.empty()
                : Optional.of(Coordinate.centerOf(gathered.stream().map(Place::getCoordinate).toList()));
    }

    private List<Place> findGathered(Region region) {
        Map<Cell, List<Place>> cells = new LinkedHashMap<>();
        for (Place place : places) {
            if (region == null || region.contains(place)) {
                cells.computeIfAbsent(Cell.of(place.getCoordinate()), cell -> new ArrayList<>()).add(place);
            }
        }
        List<Place> largest = List.of();
        for (List<Place> cell : cells.values()) {
            if (cell.size() > largest.size()) {
                largest = cell;
            }
        }
        return largest.size() * GATHERED_SHARE >= places.size() ? largest : List.of();
    }

    /** 지도를 나눈 약 2km 칸 */
    private record Cell(long latitude, long longitude) {
        private static final int LATITUDE_CELLS_PER_DEGREE = 50;
        private static final int LONGITUDE_CELLS_PER_DEGREE = 40;

        static Cell of(Coordinate coordinate) {
            return new Cell((long) Math.rint(coordinate.latitude().doubleValue() * LATITUDE_CELLS_PER_DEGREE),
                    (long) Math.rint(coordinate.longitude().doubleValue() * LONGITUDE_CELLS_PER_DEGREE));
        }
    }
}
