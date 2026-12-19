package com.fleet.platform.dto;

import java.time.Instant;

import com.fleet.platform.entity.Device;

public record DeviceView(String id, String name, String location, String status,
                         Instant lastSeenAt, Instant createdAt) {

    public static DeviceView from(Device d) {
        return new DeviceView(d.getId(), d.getName(), d.getLocation(), d.getStatus(),
                d.getLastSeenAt(), d.getCreatedAt());
    }
}