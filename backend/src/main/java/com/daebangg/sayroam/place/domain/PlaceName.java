package com.daebangg.sayroam.place.domain;

import com.daebangg.sayroam.global.exception.BusinessException;
import com.daebangg.sayroam.global.validation.InputText;
import com.daebangg.sayroam.place.domain.error.PlaceErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.HashSet;
import java.util.Set;

/** 화면에 보이는 장소 이름. */
@Embeddable
public record PlaceName(
        @Column(name = "name", nullable = false, length = MAX_LENGTH)
        String value
) {
    public static final int MAX_LENGTH = 100;

    public PlaceName {
        if (value == null || value.isEmpty()) {
            throw new BusinessException(PlaceErrorCode.PLACE_NAME_REQUIRED);
        }
        if (value.length() > MAX_LENGTH) {
            throw new BusinessException(PlaceErrorCode.PLACE_NAME_TOO_LONG);
        }
    }

    public static PlaceName from(String name) {
        return new PlaceName(InputText.trim(name));
    }

    /** 기호와 공백을 빼고 붙인 이름. 띄어쓰기가 달라도 같은 이름으로 찾는다. */
    public String joined() {
        return String.join("", InputText.words(value));
    }

    /** 두 글자씩 자른 조각이 겹치는 비율. 같으면 1, 겹치는 조각이 없으면 0이다. */
    public double likenessTo(String joinedName) {
        Set<String> pairs = pairs(joined());
        Set<String> otherPairs = pairs(joinedName);
        int total = pairs.size() + otherPairs.size();
        if (total == 0) {
            return 0;
        }
        pairs.retainAll(otherPairs);
        return 2.0 * pairs.size() / total;
    }

    private static Set<String> pairs(String text) {
        Set<String> pairs = new HashSet<>();
        for (int start = 0; start + 2 <= text.length(); start++) {
            pairs.add(text.substring(start, start + 2));
        }
        return pairs;
    }
}
