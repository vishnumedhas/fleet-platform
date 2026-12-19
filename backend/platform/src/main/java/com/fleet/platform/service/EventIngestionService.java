package com.fleet.platform.service;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import com.fleet.platform.dto.EventBatchRequest;
import com.fleet.platform.dto.EventIn;
import com.fleet.platform.dto.EventResult;
import com.fleet.platform.entity.Device;
import com.fleet.platform.entity.Event;
import com.fleet.platform.repository.DeviceRepository;
import com.fleet.platform.repository.EventRepository;

import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventIngestionService {

    public static final int MAX_BATCH_SIZE = 500;
    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);

    private final DeviceRepository deviceRepository;
    private final EventRepository eventRepository;
    private final TransactionTemplate transactionTemplate;
    private final MeterRegistry meterRegistry;

    @Value("${platform.ingestion.max-pending:5000}")
    private long maxPending;

    @Value("${platform.ingestion.retry-after-seconds:5}")
    private int retryAfterSeconds;

    public Device authenticate(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new UnauthorizedException("Missing X-API-Key header");
        }
        return deviceRepository.findByApiKeyHash(DeviceService.hash(apiKey))
                .orElseThrow(() -> new UnauthorizedException("Invalid API key"));
    }

    public void checkCapacity() {
        long pending = eventRepository.countByStatus("PENDING");
        if (pending >= maxPending) {
            log.warn("Backpressure active pending={} max={}", pending, maxPending);
            throw new BackpressureException(pending, retryAfterSeconds);
        }
    }

    public List<EventResult> ingest(Device device, EventBatchRequest request) {
        List<EventResult> results = new ArrayList<>();
        Instant latestEventTime = null;

        for (EventIn in : request.getEvents()) {
            String eventId = in.getEventId();
            String problem = validate(in);
            if (problem != null) {
                log.warn("Event rejected deviceId={} eventId={} reason={}", device.getId(), eventId, problem);
                results.add(new EventResult(eventId, "INVALID", problem));
                meterRegistry.counter("platform.events.invalid").increment();
                continue;
            }

            Instant eventTime = Instant.parse(in.getTimestamp());
            Event event = new Event();
            event.setDeviceId(device.getId());
            event.setEventId(eventId);
            event.setType(in.getType());
            event.setEventTime(eventTime);
            event.setPayload(in.getPayload() == null ? null : in.getPayload().toString());

            try {
                // each event saved in its own transaction, so one duplicate does not roll back the others
                transactionTemplate.executeWithoutResult(status -> eventRepository.saveAndFlush(event));
                results.add(new EventResult(eventId, "ACCEPTED", null));
                meterRegistry.counter("platform.events.ingested").increment();
                if (latestEventTime == null || eventTime.isAfter(latestEventTime)) {
                    latestEventTime = eventTime;
                }
            } catch (DataIntegrityViolationException e) {
                log.info("Duplicate event ignored deviceId={} eventId={}", device.getId(), eventId);
                results.add(new EventResult(eventId, "DUPLICATE", null));
                meterRegistry.counter("platform.events.duplicates").increment();
            }
        }

        touchDevice(device.getId());
        long accepted = results.stream().filter(r -> r.getStatus().equals("ACCEPTED")).count();
        log.info("Batch processed deviceId={} total={} accepted={}", device.getId(), results.size(), accepted);
        return results;
    }

    private void touchDevice(String deviceId) {
        transactionTemplate.executeWithoutResult(status -> {
            Device d = deviceRepository.findById(deviceId).orElseThrow();
            d.setLastSeenAt(Instant.now());
            d.setStatus("ONLINE");
            deviceRepository.save(d);
        });
    }

    private String validate(EventIn in) {
        if (in.getEventId() == null || in.getEventId().isBlank()) return "eventId is required";
        if (in.getEventId().length() > 64) return "eventId too long (max 64)";
        if (in.getType() == null || in.getType().isBlank()) return "type is required";
        if (in.getType().length() > 64) return "type too long (max 64)";
        if (in.getTimestamp() == null || in.getTimestamp().isBlank()) return "timestamp is required";
        Instant ts;
        try {
            ts = Instant.parse(in.getTimestamp());
        } catch (DateTimeParseException e) {
            return "timestamp must be ISO-8601 UTC, e.g. 2026-12-19T12:00:00Z";
        }
        if (ts.isAfter(Instant.now().plus(MAX_FUTURE_SKEW))) return "timestamp is in the future";
        if (in.getPayload() != null && !in.getPayload().isObject()) return "payload must be a JSON object";
        return null;
    }
}