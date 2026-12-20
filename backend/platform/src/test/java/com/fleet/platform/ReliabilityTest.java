package com.fleet.platform;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

import com.fleet.platform.entity.Device;
import com.fleet.platform.entity.Rule;
import com.fleet.platform.repository.RuleRepository;
import com.fleet.platform.service.BackpressureException;
import com.fleet.platform.service.EventWorker;
import com.fleet.platform.service.MockWebhook;

import com.fleet.platform.service.NotificationSender;

class ReliabilityTest extends IntegrationTestBase {

    @Autowired RuleRepository ruleRepository;
    @Autowired EventWorker worker;
    @Autowired NotificationSender sender;
    @Autowired MockWebhook webhook;

    @AfterEach
    void reset() {
        webhook.setFailing(false);
        ReflectionTestUtils.setField(ingestion, "maxPending", 5000L);
    }

    private void createHighTempRule() {

        Rule r = new Rule();
        r.setName("High temperature");
        r.setType("THRESHOLD");
        r.setEventType("temperature");
        r.setFieldName("temperature");
        r.setOperator("GT");
        r.setThreshold(80.0);
        r.setSeverity("HIGH");
        ruleRepository.save(r);
    }

    private void setTemp(String eventId, int temp) {
        jdbc.update("UPDATE events SET payload = ? WHERE event_id = ?", "{\"temperature\": " + temp + "}", eventId);
    }

    @Test

    void repeatedMatchesCreateOneIncidentWithIncrementedCount() {
        Device d = registerDevice("dev-t3");
        createHighTempRule();
        ingestion.ingest(d, batch(event("a", "temperature", minutesAgo(3)),
                event("b", "temperature", minutesAgo(2)),
                event("c", "temperature", minutesAgo(1))));
        setTemp("a", 95);
        setTemp("b", 70);
        setTemp("c", 99);

        worker.poll();

        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM incidents", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT occurrence_count FROM incidents", Integer.class)).isEqualTo(2);
    }


    @Test
    void eventStuckInProcessingAfterACrashIsReprocessed() {
        Device d = registerDevice("dev-t4");
        ingestion.ingest(d, batch(event("x", "temperature", minutesAgo(1))));
        jdbc.update("UPDATE events SET status='PROCESSING', locked_until = DATE_SUB(NOW(3), INTERVAL 1 MINUTE)");

        worker.poll();

        assertThat(jdbc.queryForObject("SELECT status FROM events", String.class)).isEqualTo("PROCESSED");
    }

    @Test
    void notificationIsRetriedAfterAnOutageAndThenDelivered() {
        Device d = registerDevice("dev-t5");
        createHighTempRule();
        ingestion.ingest(d, batch(event("n", "temperature", minutesAgo(1))));

        setTemp("n", 97);
        worker.poll();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notifications", Long.class)).isEqualTo(1);

        webhook.setFailing(true);
        sender.sendDue();
        assertThat(jdbc.queryForObject("SELECT status FROM notifications", String.class)).isEqualTo("PENDING");
        assertThat(jdbc.queryForObject("SELECT attempts FROM notifications", Integer.class)).isEqualTo(1);

        webhook.setFailing(false);
        jdbc.update("UPDATE notifications SET next_attempt_at = DATE_SUB(NOW(3), INTERVAL 1 MINUTE)");
        sender.sendDue();
        assertThat(jdbc.queryForObject("SELECT status FROM notifications", String.class)).isEqualTo("SENT");
    }

    @Test

    void ingestionIsRefusedWhenBacklogIsTooHigh() {
        Device d = registerDevice("dev-t6");
        ingestion.ingest(d, batch(event("p", "temperature", minutesAgo(1))));
        ReflectionTestUtils.setField(ingestion, "maxPending", 1L);

        assertThatThrownBy(() -> ingestion.checkCapacity()).isInstanceOf(BackpressureException.class);
    }
}