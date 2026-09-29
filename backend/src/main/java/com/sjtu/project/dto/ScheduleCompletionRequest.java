package com.sjtu.project.dto;

import jakarta.validation.constraints.NotNull;

public record ScheduleCompletionRequest(@NotNull Boolean done) {}
