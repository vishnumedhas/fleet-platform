package com.fleet.platform.dto;

import java.time.Instant;

import com.fleet.platform.entity.Event;

public record EventView(Long id, String deviceId, String eventId, String type,
                        Instant eventTime, Instant receivedAt, String status, String payload) {

    public static EventView from(Event e) {
        return new EventView(e.getId(), e.getDeviceId(), e.getEventId(), e.getType(),
                e.getEventTime(), e.getReceivedAt(), e.getStatus(), e.getPayload());
    }
}