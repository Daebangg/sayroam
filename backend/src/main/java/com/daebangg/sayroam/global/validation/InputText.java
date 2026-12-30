package com.daebangg.sayroam.global.validation;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

public final class InputText {
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

    private InputText() { }

    /** JavaScript trim과 같은 공백·구분자·BOM만 앞뒤에서 제거한다. 내부 문자는 유지한다. */
    public static String trim(String value) {
        if (value == null) return null;
        int start = 0;
        int end = value.length();
        while (start < end && isTrimmable(value.charAt(start))) start++;
        while (end > start && isTrimmable(value.charAt(end - 1))) end--;
        return value.substring(start, end);
    }

    /** 글자와 숫자가 이어진 조각을 소문자로 준다. 자모가 풀린 한글(NFD)은 합쳐서 본다. */
    public static List<String> words(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        return WORD.matcher(normalized).results().map(MatchResult::group).toList();
    }

    private static boolean isTrimmable(char character) {
        return character == ' ' || character == '\t' || character == '\n' || character == '\u000B'
                || character == '\f' || character == '\r' || character == '\uFEFF'
                || Character.isSpaceChar(character);
    }
}
