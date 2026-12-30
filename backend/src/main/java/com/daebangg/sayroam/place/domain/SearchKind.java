package com.daebangg.sayroam.place.domain;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** 회원이 말한 장소 종류. "카페"처럼 분류보다 좁은 말은 이름·업종에 들어가는 글자(industry)로 가린다. */
public record SearchKind(List<PlaceCategory> categories, String industry) {
    /** 종류를 말하지 않음 */
    public static final SearchKind ANY = new SearchKind(List.of(), "");
    public static final SearchKind SIGHT = new SearchKind(List.of(PlaceCategory.ATTRACTION, PlaceCategory.CULTURE), "");

    private static final List<PlaceCategory> FOOD = List.of(PlaceCategory.RESTAURANT);
    private static final List<PlaceCategory> STAY = List.of(PlaceCategory.LODGING);
    private static final Map<String, SearchKind> BY_WORD = new HashMap<>();

    static {
        // 분류 전체
        put(FOOD, "", "맛집", "음식점", "밥집", "식당");
        put(STAY, "", "숙소", "숙박");
        put(SIGHT.categories(), "", "관광지", "명소");
        put(List.of(PlaceCategory.ACTIVITY), "", "레포츠");
        put(List.of(PlaceCategory.SHOPPING), "", "쇼핑");
        // 데이터의 업종 이름이 회원이 쓰는 말과 다른 것
        put(FOOD, "카페", "카페", "커피", "커피숍");
        put(FOOD, "빵/도넛", "빵집", "베이커리");
        put(FOOD, "주점", "술집");
        put(FOOD, "버거", "햄버거");
        put(FOOD, "돈가스", "돈까스");
        put(FOOD, "중국집", "짜장면");
        put(FOOD, "고기", "고기집");
        put(STAY, "게스트", "게스트하우스");
        put(List.of(PlaceCategory.LODGING, PlaceCategory.ACTIVITY), "캠핑", "캠핑장");
        // 말 그대로 찾는 것
        putSame(FOOD, "치킨", "피자", "국밥", "냉면", "막국수", "칼국수", "국수", "삼겹살", "갈비", "곱창", "족발", "보쌈",
                "초밥", "라멘", "파스타", "떡볶이", "김밥", "마라탕", "쌀국수", "해장국", "감자탕", "닭갈비", "찜닭", "설렁탕",
                "추어탕", "조개구이", "장어", "대게", "횟집", "중국집", "한정식", "비빔밥", "분식", "뷔페", "브런치", "빙수",
                "와인", "밀면", "흑돼지", "우동");
        putSame(STAY, "호텔", "펜션", "모텔", "리조트");
    }

    // "막국수"가 "국수"로 끝나는 것처럼 겹치면 긴 낱말이 맞다
    private static final List<String> LONGEST_WORDS_FIRST = BY_WORD.keySet().stream()
            .sorted(Comparator.comparingInt(String::length).reversed())
            .toList();

    private static void put(List<PlaceCategory> categories, String industry, String... words) {
        for (String word : words) {
            BY_WORD.put(word, new SearchKind(categories, industry));
        }
    }

    private static void putSame(List<PlaceCategory> categories, String... words) {
        for (String word : words) {
            put(categories, word, word);
        }
    }

    public static Optional<SearchKind> of(String word) {
        return Optional.ofNullable(BY_WORD.get(word));
    }

    /** "경주맛집"처럼 낱말 끝에 붙은 종류 */
    static Optional<String> suffixOf(String word) {
        return LONGEST_WORDS_FIRST.stream().filter(word::endsWith).findFirst();
    }

    public boolean matches(Place place) {
        return (categories.isEmpty() || categories.contains(place.getCategory()))
                && place.getName().value().contains(industry);
    }
}
