package com.fleet.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.fleet.platform.dto.EventResult;
import com.fleet.platform.entity.Device;

class IngestionTest extends IntegrationTestBase {

    @Test
    void duplicateEventIsIgnored() {
        Device device = registerDevice("dev-t1");


        List<EventResult> first = ingestion.ingest(device, batch(event("e1", "temperature", minutesAgo(5))));
        List<EventResult> second = ingestion.ingest(device, batch(event("e1", "temperature", minutesAgo(5))));

        assertThat(first.get(0).getStatus()).isEqualTo("ACCEPTED");
        assertThat(second.get(0).getStatus()).isEqualTo("DUPLICATE");
        assertThat(countEvents()).isEqualTo(1);
    }

    @Test
    void malformedEventIsRejectedWhileValidOnesInTheSameBatchPass() {
        Device device = registerDevice("dev-t2");

        List<EventResult> results = ingestion.ingest(device, batch(
                event("good-1", "temperature", minutesAgo(3)),
                event("bad-1", "temperature", "not-a-date"),

                event("good-2", "status", minutesAgo(2))));

        assertThat(results.get(0).getStatus()).isEqualTo("ACCEPTED");
        assertThat(results.get(1).getStatus()).isEqualTo("INVALID");
        assertThat(results.get(2).getStatus()).isEqualTo("ACCEPTED");
        assertThat(countEvents()).isEqualTo(2);
    }
}