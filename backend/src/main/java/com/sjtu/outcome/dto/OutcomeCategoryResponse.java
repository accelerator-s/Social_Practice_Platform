package com.sjtu.outcome.dto;
import com.sjtu.outcome.domain.OutcomeCategory;
public record OutcomeCategoryResponse(String id, String name, String description) {
    public static OutcomeCategoryResponse from(OutcomeCategory category) {
        return category == null ? null : new OutcomeCategoryResponse(category.getId().toString(), category.getName(), category.getDescription());
    }
}
