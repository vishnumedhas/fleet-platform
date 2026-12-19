package com.fleet.platform.service;

import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.fleet.platform.entity.Incident;
import com.fleet.platform.entity.Notification;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;


@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationSender {

    private static final int MAX_ATTEMPTS = 5;

    private final NotificationRepository notificationRepository;
    private final IncidentRepository incidentRepository;
    private final MockWebhook webhook;
    private final TransactionTemplate tx;

    @Scheduled(fixedDelay = 2000)
    public void sendDue() {
        List<Notification> due = notificationRepository

                .findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByIdAsc("PENDING", Instant.now());
        for (Notification n : due) {
            sendOne(n.getId());
        }
    }

    private void sendOne(Long id) {
        tx.executeWithoutResult(s -> {
            Notification n = notificationRepository.findById(id).orElseThrow();
            Incident incident = incidentRepository.findById(n.getIncidentId()).orElseThrow();
            try {
                webhook.send(incident);
                n.setStatus("SENT");
                n.setLastError(null);
            } catch (Exception e) {
                n.setAttempts(n.getAttempts() + 1);

                n.setLastError(String.valueOf(e.getMessage()));
                if (n.getAttempts() >= MAX_ATTEMPTS) {
                    n.setStatus("FAILED");
                    log.error("Notification FAILED permanently id={} incident={} error={}", id,
                            n.getIncidentId(), e.getMessage());
                } else {
                    long delay = 5L * (1L << (n.getAttempts() - 1)); // 5, 10, 20, 40 seconds
                    n.setNextAttemptAt(Instant.now().plusSeconds(delay));
                    log.warn("Notification retry id={} attempt={} in {}s error={}", id, n.getAttempts(),
                            delay, e.getMessage());
                }
            }
        });
    }
}