package com.daebangg.sayroam.place.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** 전국 지역 표. 회원이 말한 지역이 어디인지 찾는다. */
public class RegionTable {
    private static final String BRANCH_SUFFIX = "점";
    private static final int MIN_NAME_LENGTH = 2;

    private final List<Region> regions;
    private final Set<String> names;
    // "경주시청"이 "경주"가 아니라 "경주시"로 시작하는 것처럼 겹치면 긴 이름이 맞다
    private final List<String> longestNamesFirst;

    public RegionTable(List<Region> regions) {
        this.regions = List.copyOf(regions);
        this.names = regions.stream().flatMap(region -> region.names().stream()).collect(Collectors.toUnmodifiableSet());
        this.longestNamesFirst = names.stream().sorted(Comparator.comparingInt(String::length).reversed()).toList();
    }

    boolean isName(String word) {
        return names.contains(word);
    }

    /** 이름이 겹치면 지도가 있는 시도의 지역을, 거기에 없으면 장소가 많은 지역을 고른다. */
    Optional<Region> find(List<String> words, RegionPath here) {
        List<String> regionWords = words.stream().filter(this::isName).toList();
        return regions.stream()
                .filter(region -> isMeantBy(regionWords, region))
                .max(Comparator.comparing((Region region) -> region.path().isSameProvince(here))
                        .thenComparing(Region::placeCount));
    }

    // "경기 광주"는 "광주"라고 불리면서 "경기" 안에 있는 경기 광주시다
    private boolean isMeantBy(List<String> regionWords, Region region) {
        return regionWords.stream().anyMatch(region::isCalled)
                && regionWords.stream().allMatch(word -> regions.stream()
                .anyMatch(wider -> wider.isCalled(word) && wider.contains(region.path())));
    }

    /** 붙여 쓴 말의 앞이나 뒤에서 지역 이름을 뗀다. 뗄 수 없으면 그대로 준다. */
    List<String> split(String word) {
        String withoutBranch = word.endsWith(BRANCH_SUFFIX) ? word.substring(0, word.length() - 1) : word;
        for (String name : longestNamesFirst) {
            if (withoutBranch.length() - name.length() < MIN_NAME_LENGTH) {
                continue;
            }
            if (word.startsWith(name)) {
                return List.of(name, word.substring(name.length()));
            }
            if (withoutBranch.endsWith(name)) {
                return List.of(withoutBranch.substring(0, withoutBranch.length() - name.length()), name);
            }
        }
        return List.of(word);
    }
}
