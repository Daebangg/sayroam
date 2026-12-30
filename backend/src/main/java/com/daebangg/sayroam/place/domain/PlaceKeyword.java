package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.exception.CommonErrorCode;
import com.daebangg.sayroam.global.validation.InputText;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** 회원이 입력한 장소 검색어. */
public record PlaceKeyword(String value) {
    public static final int MAX_LENGTH = 100;

    // 어떤 장소를 찾는지 알려 주지 않는 말
    private static final Set<String> IGNORED_WORDS = Set.of("근처", "주변", "추천", "여행");

    public PlaceKeyword {
        if (value == null || value.length() > MAX_LENGTH || InputText.trim(value).isEmpty()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 기호로만 이루어진 검색어는 낱말이 없다. */
    public List<String> words() {
        return withoutIgnored(InputText.words(value)).stream().distinct().toList();
    }

    private static List<String> withoutIgnored(List<String> words) {
        return words.stream().filter(word -> !IGNORED_WORDS.contains(word)).toList();
    }

    /** "경주맛집"처럼 붙여 쓴 마지막 낱말까지 나눈다. 그 이름의 장소가 있는지 알아야 해서 names로 이름을 찾는다. */
    public List<String> splitWords(RegionTable regionTable, NameLookup names) {
        List<String> words = words();
        if (words.isEmpty()) {
            return words;
        }
        List<String> split = new ArrayList<>(words.subList(0, words.size() - 1));
        split.addAll(splitLast(words.getLast(), regionTable, names));
        return withoutIgnored(split);
    }

    private List<String> splitLast(String word, RegionTable regionTable, NameLookup names) {
        if (SearchKind.of(word).isPresent() || regionTable.isName(word)) {
            return List.of(word);
        }
        Optional<String> kind = SearchKind.suffixOf(word);
        if (kind.isPresent()) {
            String front = word.substring(0, word.length() - kind.get().length());
            if (regionTable.isName(front) || names.find(List.of(front)).isNeighborhoodName()) {
                return List.of(front, kind.get());
            }
        }
        return names.find(List.of(word)).isNone() ? regionTable.split(word) : List.of(word);
    }
}
