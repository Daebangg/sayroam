package com.daebangg.sayroam.place.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class NameLookupTest {
    private final List<List<String>> searched = new ArrayList<>();
    private final NameLookup names = new NameLookup(words -> {
        searched.add(words);
        return NamedPlaces.NONE;
    });

    @Test
    void 같은_이름은_한_번만_찾는다() {
        // when
        names.find(List.of("불국사"));
        names.find(List.of("불국사"));
        names.find(List.of("경복궁"));

        // then
        assertThat(searched).containsExactly(List.of("불국사"), List.of("경복궁"));
    }

    @Test
    void 이름이_없거나_한_글자뿐이면_찾지_않는다() {
        // when & then
        assertThat(names.find(List.of()).isNone()).isTrue();
        assertThat(names.find(List.of("궁")).isNone()).isTrue();
        assertThat(searched).isEmpty();
    }

    @Test
    void 첫_낱말이_한_글자여도_다른_낱말이_있으면_찾는다() {
        // when
        names.find(List.of("더", "베이", "101"));

        // then
        assertThat(searched).containsExactly(List.of("더", "베이", "101"));
    }
}
