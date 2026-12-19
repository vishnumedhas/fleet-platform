package com.fleet.platform.dto;



import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
public class EventIn {
    private String eventId;
    private String type;
    private String timestamp;   // ISO-8601, e.g. 2026-12-19T12:00:00Z
    private JsonNode payload;   // any JSON object
}