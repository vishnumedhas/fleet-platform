package com.fleet.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class EventResult {
    private String eventId;
    private String status;   // ACCEPTED / DUPLICATE / INVALID
    private String reason;   // null unless INVALID
}