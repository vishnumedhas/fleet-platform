package com.fleet.platform.service;

import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.stereotype.Component;

import com.fleet.platform.entity.Incident;

import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class MockWebhook {

    // flip this at runtime to simulate an outage of the external notification service
    private final AtomicBoolean failing = new AtomicBoolean(false);


    public void setFailing(boolean value) {
        failing.set(value);
    }

    public boolean isFailing() {
        return failing.get();
    }

    public void send(Incident incident) {
        if (failing.get()) {
            throw new IllegalStateException("Webhook unavailable (simulated outage)");
        }
        log.info("NOTIFY operator: [{}] {} (incident {})", incident.getSeverity(), incident.getTitle(),
                incident.getId());
    }

}