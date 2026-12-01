package com.sjtu.activity.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

// 活动绑定地点下标的逗号串编解码，落库与出参共用。
public final class LocationSeqs {

    private LocationSeqs() {
    }

    public static List<Integer> parse(String value) {
        if (value == null || value.isBlank()) return List.of();
        List<Integer> result = new ArrayList<>();
        for (String part : value.split(",")) {
            try {
                result.add(Integer.parseInt(part.trim()));
            } catch (NumberFormatException ignored) {
                // 手工改库产生的脏值直接跳过
            }
        }
        return List.copyOf(result);
    }

    public static String join(List<Integer> seqs) {
        if (seqs == null || seqs.isEmpty()) return null;
        return seqs.stream().map(String::valueOf).collect(Collectors.joining(","));
    }
}
