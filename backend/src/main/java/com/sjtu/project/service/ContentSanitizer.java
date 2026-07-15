package com.sjtu.project.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

@Component
public class ContentSanitizer {

    private static final Safelist SAFELIST = Safelist.basic();

    public List<Object> clean(List<Object> content) {
        if (content == null) return List.of();
        List<Object> result = new ArrayList<>(content.size());
        for (Object item : content) {
            result.add(cleanValue(item));
        }
        return result;
    }

    public String cleanText(String text) {
        return text == null ? null : Jsoup.clean(text, SAFELIST);
    }

    private Object cleanValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> cleaned = new LinkedHashMap<>();
            map.forEach((key, item) -> {
                String name = String.valueOf(key);
                if (("text".equals(name) || "heading".equals(name)) && item instanceof String text) {
                    cleaned.put(name, cleanText(text));
                } else {
                    cleaned.put(name, cleanValue(item));
                }
            });
            return cleaned;
        }
        if (value instanceof List<?> list) {
            List<Object> cleaned = new ArrayList<>(list.size());
            for (Object item : list) cleaned.add(cleanValue(item));
            return cleaned;
        }
        return value;
    }
}
