package com.daebangg.sayroam.place.domain;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** 무엇을 어디에서 찾는지. words는 지역과 종류를 뺀 이름이고, region은 말하지 않았으면 null이다. */
public record SearchCondition(List<String> words, SearchKind kind, Region region, Coordinate center) {
    public static final int RESULT_SIZE = 5;

    // 실제 검색어로 비교해 정한 점수 비율
    private static final double NAME_WEIGHT = 0.5;
    private static final double TOUR_SPOT_SCORE = 0.4;
    private static final double POPULARITY_WEIGHT = 0.08;
    private static final double DISTANCE_WEIGHT = 0.425;
    private static final double DISTANCE_UNIT_KM = 0.3;
    private static final double OTHER_REGION_PENALTY = 1;

    /** here는 지도 중심이 있는 지역이다. */
    public static SearchCondition of(List<String> words, RegionTable regionTable, Coordinate mapCenter, RegionPath here) {
        Optional<SearchKind> lastKind = words.isEmpty() ? Optional.empty() : SearchKind.of(words.getLast());
        if (lastKind.isPresent()) {
            return locate(words.subList(0, words.size() - 1), lastKind.get(), regionTable, mapCenter, here);
        }
        Optional<SearchKind> firstKind = words.isEmpty() ? Optional.empty() : SearchKind.of(words.getFirst());
        List<String> others = words.stream().skip(1).toList();
        if (firstKind.isPresent() && others.stream().allMatch(regionTable::isName)) {
            return locate(others, firstKind.get(), regionTable, mapCenter, here);
        }
        return locate(words, SearchKind.ANY, regionTable, mapCenter, here);
    }

    private static SearchCondition locate(List<String> words, SearchKind kind, RegionTable regionTable,
                                          Coordinate mapCenter, RegionPath here) {
        Region region = regionTable.find(words, here).orElse(null);
        if (region == null) {
            return new SearchCondition(words, kind, null, mapCenter);
        }
        List<String> names = words.stream().filter(word -> !regionTable.isName(word)).toList();
        boolean onlyRegion = names.isEmpty() && kind.equals(SearchKind.ANY);
        return new SearchCondition(names, onlyRegion ? SearchKind.SIGHT : kind, region,
                region.contains(here) ? mapCenter : region.center());
    }

    public boolean isEmpty() {
        return words.isEmpty() && !hasKind();
    }

    public boolean hasKind() {
        return !kind.equals(SearchKind.ANY);
    }

    /** "경주 관광지"처럼 지역의 관광지 전체를 찾는지 */
    public boolean wantsRegionSights() {
        return region != null && words.isEmpty() && kind.equals(SearchKind.SIGHT);
    }

    /** "홍대 샤브샤브"처럼 이름으로 못 찾은 말의 첫 낱말을 동네로 볼 수 있는지 */
    public boolean mayStartWithNeighborhood(NamedPlaces named) {
        return named.isNone() && words.size() > 1;
    }

    public List<String> firstWord() {
        return words.subList(0, 1);
    }

    /** 이름이 가리키는 자리로 옮겨 종류만으로 찾는다. */
    public SearchCondition aroundSpot(Coordinate spot) {
        return new SearchCondition(List.of(), kind, region, spot);
    }

    /** 첫 낱말이 가리키는 동네로 옮겨 나머지 낱말로 찾는다. */
    public SearchCondition aroundFirstWord(Coordinate spot) {
        return new SearchCondition(words.subList(1, words.size()), kind, region, spot);
    }

    public boolean needsWiderArea(List<Place> nearby, NamedPlaces named) {
        return nearby.size() < RESULT_SIZE && (hasKind() || named.places().isEmpty());
    }

    /** 이름으로 찾은 곳과 근처에서 찾은 곳을 합쳐 점수가 높은 순으로 고른다. */
    public List<Place> best(NamedPlaces named, List<Place> nearby) {
        Map<Long, Place> candidates = new LinkedHashMap<>();
        Stream.concat(named.ofKind(kind).stream(), nearby.stream())
                .forEach(place -> candidates.putIfAbsent(place.getId(), place));
        String joinedName = String.join("", words);
        return candidates.values().stream()
                .map(place -> new ScoredPlace(place, score(place, joinedName)))
                .sorted(Comparator.comparingDouble(ScoredPlace::score).reversed()
                        .thenComparing(scored -> scored.place().getId()))
                .limit(RESULT_SIZE)
                .map(ScoredPlace::place)
                .toList();
    }

    private double score(Place place, String joinedName) {
        double score = NAME_WEIGHT * place.getName().likenessTo(joinedName);
        if (place.isTourSpot()) {
            score += TOUR_SPOT_SCORE + POPULARITY_WEIGHT * Math.log(1 + place.getPopularity()) / Math.log(2);
        }
        // 가까울수록 차이를 크게 본다. 300m와 3km는 다르지만 100km와 103km는 비슷하다.
        score -= DISTANCE_WEIGHT * Math.log10(1 + center.distanceKmTo(place.getCoordinate()) / DISTANCE_UNIT_KM);
        return region == null || region.contains(place) ? score : score - OTHER_REGION_PENALTY;
    }

    private record ScoredPlace(Place place, double score) {
    }
}
