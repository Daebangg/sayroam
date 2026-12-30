package com.daebangg.sayroam.place.domain;

import java.util.Comparator;
import java.util.List;

/** 이름 가운데까지 빨리 찾으려고 메모리에 올려 둔 관광공사 장소. DB의 place와 같은 데이터다. */
public class TourPlaces {
    private volatile List<Entry> entries = List.of();

    public void replaceAll(List<Place> places) {
        entries = places.stream().map(Entry::of).toList();
    }

    /** 이름 어디에든 모든 낱말이 있는 장소 */
    public List<Place> findNamed(List<String> words) {
        return entries.stream()
                .filter(entry -> words.stream().allMatch(entry.joinedName::contains))
                .map(Entry::place)
                .toList();
    }

    /** 좌표가 있는 지역. 주소가 있는 가장 가까운 장소로 안다. */
    public RegionPath regionPathAt(Coordinate coordinate) {
        return entries.stream()
                .filter(entry -> !entry.regionPath.isUnknown())
                .min(Comparator.comparingDouble(entry -> coordinate.distanceKmTo(entry.place.getCoordinate())))
                .map(Entry::regionPath)
                .orElseGet(() -> RegionPath.from(null));
    }

    public List<Place> findFamousSights(Region region, int size) {
        return entries.stream()
                .filter(entry -> region.contains(entry.regionPath) && SearchKind.SIGHT.matches(entry.place))
                .map(Entry::place)
                .sorted(Comparator.comparingInt(Place::getPopularity).reversed().thenComparing(Place::getId))
                .limit(size)
                .toList();
    }

    // 검색할 때마다 5만 곳의 이름과 주소를 다시 읽지 않도록 미리 계산한다
    private record Entry(Place place, String joinedName, RegionPath regionPath) {
        static Entry of(Place place) {
            return new Entry(place, place.getName().joined(), RegionPath.from(place.getAddress()));
        }
    }
}
