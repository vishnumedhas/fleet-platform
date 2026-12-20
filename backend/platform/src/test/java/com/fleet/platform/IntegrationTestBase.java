package com.fleet.platform;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import com.fleet.platform.dto.DeviceRegisterRequest;
import com.fleet.platform.dto.EventBatchRequest;
import com.fleet.platform.dto.EventIn;
import com.fleet.platform.entity.Device;
import com.fleet.platform.service.DeviceService;
import com.fleet.platform.service.EventIngestionService;


@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3307/fleet_test?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
        "platform.scheduling.enabled=false"
})
public abstract class IntegrationTestBase {

    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected DeviceService deviceService;
    @Autowired
    protected EventIngestionService ingestion;

    @BeforeEach
    void cleanDatabase() {

        for (String table : List.of("notifications", "rule_evaluations", "incident_events",
                "incidents", "events", "rules", "devices")) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    protected Device registerDevice(String id) {
        DeviceRegisterRequest req = new DeviceRegisterRequest();
        req.setDeviceId(id);
        req.setName("Test " + id);
        String apiKey = deviceService.register(req).getApiKey();
        return ingestion.authenticate(apiKey);
    }

    protected EventIn event(String eventId, String type, String timestamp) {
        EventIn e = new EventIn();

        e.setEventId(eventId);
        e.setType(type);
        e.setTimestamp(timestamp);
        return e;
    }

    protected String minutesAgo(int minutes) {
        return Instant.now().minusSeconds(minutes * 60L).toString();
    }

    protected EventBatchRequest batch(EventIn... events) {
        EventBatchRequest b = new EventBatchRequest();
        b.setEvents(List.of(events));
        return b;
    }


    protected long countEvents() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM events", Long.class);
    }
}