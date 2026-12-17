package com.sjtu.outcome.dto;

// 每次审核独立编号，名称、审核人及意见保留当时的快照。
public record ReviewRecordResponse(
    String id,
    String kind,
    String target,
    String action,
    String reviewer,
    String at,
    String note
) {
}
