package com.fleet.platform.service;

import org.springframework.stereotype.Component;

import com.fleet.platform.repository.EventRepository;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.NotificationRepository;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;

@Component
public class PlatformMetrics {

    public PlatformMetrics(MeterRegistry registry, EventRepository events,
                           IncidentRepository incidents, NotificationRepository notifications) {
        Gauge.builder("platform.events.backlog", events, e -> e.countByStatus("PENDING")).register(registry);
        Gauge.builder("platform.events.dead", events, e -> e.countByStatus("DEAD")).register(registry);
        Gauge.builder("platform.incidents.open", incidents, i -> i.countByOpenFlag((byte) 1)).register(registry);
        Gauge.builder("platform.notifications.pending", notifications, n -> n.countByStatus("PENDING"))
                .register(registry);
        Gauge.builder("platform.notifications.failed", notifications, n -> n.countByStatus("FAILED"))
                .register(registry);
    }
}