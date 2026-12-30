package com.daebangg.sayroam.place.domain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** 검색 한 번에서 쓰는 이름 찾기. 낱말을 나눌 때와 장소를 찾을 때 같은 이름을 두 번 조회하지 않게 기억한다. */
public class NameLookup {
    // 한 글자로 시작하는 이름은 너무 많아 도움이 되지 않는다
    private static final int MIN_FIRST_WORD_LENGTH = 2;

    private final Function<List<String>, NamedPlaces> finder;
    private final Map<List<String>, NamedPlaces> found = new HashMap<>();

    public NameLookup(Function<List<String>, NamedPlaces> finder) {
        this.finder = finder;
    }

    public NamedPlaces find(List<String> words) {
        if (words.isEmpty() || words.getFirst().length() < MIN_FIRST_WORD_LENGTH) {
            return NamedPlaces.NONE;
        }
        return found.computeIfAbsent(words, finder);
    }
}
