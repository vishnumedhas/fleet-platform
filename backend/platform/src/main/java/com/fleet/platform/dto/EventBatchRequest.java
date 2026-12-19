package com.fleet.platform.dto;

import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class EventBatchRequest {
    private List<EventIn> events;
}