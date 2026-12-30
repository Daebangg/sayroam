package com.daebangg.sayroam.place.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** 넓은 곳부터 적은 행정구역. 예: [경기, 수원시, 장안구]. 주소를 읽지 못하면 비어 있다. */
public record RegionPath(List<String> levels) {
    private static final Map<String, String> SHORT_PROVINCES = Map.of(
            "충청북도", "충북", "충청남도", "충남",
            "전라북도", "전북", "전북특별자치도", "전북", "전라남도", "전남",
            "경상북도", "경북", "경상남도", "경남");
    private static final int SHORT_PROVINCE_LENGTH = 2;

    // 광주와 전남이 합쳐진 전남광주통합특별시. 옛 광주의 구는 광주로, 나머지는 전남으로 본다.
    private static final String MERGED_GWANGJU = "전남광주";
    private static final Set<String> GWANGJU_DISTRICTS = Set.of("동구", "서구", "남구", "북구", "광산구");

    // 세종은 시·군·구가 없어 "세종특별자치시 조치원읍"과 "세종특별자치시 세종특별자치시 조치원읍"이 섞여 있다.
    private static final Pattern SEJONG_WRITTEN_ONCE = Pattern.compile("^세종특별자치시 (?!세종)");
    private static final Pattern CITY = Pattern.compile("[가-힣]*[시군구]");
    private static final Pattern DISTRICT = Pattern.compile("[가-힣]*[구읍]");

    public RegionPath {
        levels = List.copyOf(levels);
    }

    public static RegionPath from(String address) {
        if (address == null || address.isBlank()) {
            return new RegionPath(List.of());
        }
        String[] parts = SEJONG_WRITTEN_ONCE.matcher(address.strip())
                .replaceFirst("세종특별자치시 세종특별자치시 ")
                .split("\\s+");
        List<String> levels = new ArrayList<>();
        levels.add(province(parts));
        if (parts.length > 1 && CITY.matcher(parts[1]).matches()) {
            levels.add(parts[1]);
        }
        if (parts.length > 2 && DISTRICT.matcher(parts[2]).matches()) {
            levels.add(parts[2]);
        }
        return new RegionPath(levels);
    }

    private static String province(String[] parts) {
        String name = parts[0];
        if (name.startsWith(MERGED_GWANGJU) && parts.length > 1 && GWANGJU_DISTRICTS.contains(parts[1])) {
            return "광주";
        }
        return SHORT_PROVINCES.getOrDefault(name,
                name.substring(0, Math.min(SHORT_PROVINCE_LENGTH, name.length())));
    }

    public boolean isUnknown() {
        return levels.isEmpty();
    }

    public boolean isInside(RegionPath wider) {
        return levels.size() >= wider.levels.size() && levels.subList(0, wider.levels.size()).equals(wider.levels);
    }

    public boolean isSameProvince(RegionPath other) {
        return !levels.isEmpty() && !other.levels.isEmpty() && levels.getFirst().equals(other.levels.getFirst());
    }
}
