package com.sjtu.project.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sjtu.support.exception.BusinessException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

// 项目行内 JSON 列（content / schedule / outcomesPlan）的读写。
@Component
public class ProjectJson {

    private static final TypeReference<List<Object>> OBJECT_LIST = new TypeReference<>() {};
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {};

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Object> readObjectList(String json) {
        return read(json, OBJECT_LIST);
    }

    public List<String> readStringList(String json) {
        return read(json, STRING_LIST);
    }

    private <T> List<T> read(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) return List.of();
        try {
            List<T> value = objectMapper.readValue(json, type);
            return value == null ? List.of() : value;
        } catch (JsonProcessingException e) {
            // 落库数据必须可解析，损坏即失败，不做降级。
            throw new IllegalStateException("项目 JSON 列数据损坏", e);
        }
    }

    // 入参列表序列化为 JSON 文本；空列表存 null，避免无谓占位。
    public String write(List<?> value) {
        if (value == null || value.isEmpty()) return null;
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_PROJECT_PAYLOAD", "项目内容格式无效");
        }
    }
}
