package com.fleet.platform.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

import com.fleet.platform.repository.EventRepository;
import com.fleet.platform.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class QueueHealthIndicator implements HealthIndicator {

    private final EventRepository eventRepository;
    private final NotificationRepository notificationRepository;

    @Value("${platform.ingestion.max-pending:5000}")
    private long maxPending;

    @Override
    public Health health() {
        long pending = eventRepository.countByStatus("PENDING");
        long dead = eventRepository.countByStatus("DEAD");
        long notesFailed = notificationRepository.countByStatus("FAILED");

        Health.Builder builder = pending >= maxPending ? Health.outOfService() : Health.up();
        return builder
                .withDetail("pendingEvents", pending)
                .withDetail("maxPending", maxPending)
                .withDetail("deadEvents", dead)
                .withDetail("failedNotifications", notesFailed)
                .build();
    }
}