package com.fleet.platform.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.fleet.platform.entity.Event;
import com.fleet.platform.repository.EventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Component
@RequiredArgsConstructor
@Slf4j
public class EventWorker {

//    private static final int BATCH = 50;
    private static final int MAX_ATTEMPTS = 5;
    private static final Duration LEASE = Duration.ofSeconds(30);

    private final EventRepository eventRepository;
    private final TransactionTemplate tx;

    private final RulesEngine rulesEngine;
    @Scheduled(fixedDelay = 1000)
    public void poll() {
        int released = tx.execute(s -> eventRepository.releaseExpiredLeases(Instant.now()));
        if (released > 0) {

            log.warn("Released {} events with expired leases", released);
        }

        List<Long> claimed = tx.execute(s -> {
            List<Event> events = eventRepository.claimPending();
            Instant lease = Instant.now().plus(LEASE);
            for (Event e : events) {
                e.setStatus("PROCESSING");
                e.setLockedUntil(lease);
            }
            return events.stream().map(Event::getId).toList();
        });

        for (Long id : claimed) {
            processOne(id);
        }

    }

    private void processOne(Long id) {
        try {
            tx.executeWithoutResult(s -> {
                Event e = eventRepository.findById(id).orElseThrow();
                handle(e);
                e.setStatus("PROCESSED");
                e.setLockedUntil(null);
                e.setLastError(null);
            });
        } catch (Exception ex) {
            log.error("Processing failed eventId={} error={}", id, ex.toString());
            tx.executeWithoutResult(s -> {
                Event e = eventRepository.findById(id).orElseThrow();
                e.setAttempts(e.getAttempts() + 1);

                e.setLastError(String.valueOf(ex.getMessage()));
                e.setLockedUntil(null);
                e.setStatus(e.getAttempts() >= MAX_ATTEMPTS ? "DEAD" : "PENDING");
            });
        }
    }

    // Part D replaces this with the rules engine
    private void handle(Event e) {
        log.info("Processing event id={} deviceId={} type={}", e.getId(), e.getDeviceId(), e.getType());
        rulesEngine.evaluate(e);
    }
}