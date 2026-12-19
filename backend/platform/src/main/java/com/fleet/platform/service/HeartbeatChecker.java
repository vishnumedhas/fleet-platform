package com.fleet.platform.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import com.fleet.platform.entity.Device;
import com.fleet.platform.entity.Incident;
import com.fleet.platform.entity.Notification;
import com.fleet.platform.entity.Rule;
import com.fleet.platform.entity.RuleEvaluation;
import com.fleet.platform.repository.DeviceRepository;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.NotificationRepository;
import com.fleet.platform.repository.RuleEvaluationRepository;
import com.fleet.platform.repository.RuleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class HeartbeatChecker {

    private final RuleRepository ruleRepository;
    private final DeviceRepository deviceRepository;
    private final IncidentRepository incidentRepository;
    private final RuleEvaluationRepository evaluationRepository;
    private final NotificationRepository notificationRepository;
    private final TransactionTemplate tx;

    @Scheduled(fixedDelay = 10000)
    public void check() {
        try {
            tx.executeWithoutResult(s -> run());
        } catch (Exception e) {
            log.error("Heartbeat check failed: {}", e.toString());
        }
    }

    private void run() {
        List<Rule> rules = ruleRepository.findByEnabledTrue().stream()
                .filter(r -> "HEARTBEAT_MISSING".equals(r.getType()))
                .toList();
        if (rules.isEmpty()) return;

        Instant now = Instant.now();
        List<Device> devices = deviceRepository.findByLastSeenAtIsNotNull();

        for (Rule rule : rules) {
            Duration limit = Duration.ofSeconds(rule.getDurationSec());
            for (Device device : devices) {
                String key = rule.getId() + ":" + device.getId();
                Incident open = incidentRepository.findByDedupeKeyAndOpenFlag(key, (byte) 1).orElse(null);
                boolean silent = Duration.between(device.getLastSeenAt(), now).compareTo(limit) > 0;

                if (silent) {
                    device.setStatus("OFFLINE");
                    deviceRepository.save(device);
                    if (open == null) {
                        Incident i = new Incident();
                        i.setRuleId(rule.getId());
                        i.setDeviceId(device.getId());
                        i.setSeverity(rule.getSeverity());
                        i.setTitle("Device " + device.getId() + " silent for more than "
                                + rule.getDurationSec() + "s");
                        i.setDedupeKey(key);
                        i.setLastEventAt(device.getLastSeenAt());
                        incidentRepository.saveAndFlush(i);

                        // NEW: outbox row, saved in the same transaction as the incident
                        Notification note = new Notification();
                        note.setIncidentId(i.getId());
                        notificationRepository.save(note);

                        record(device, rule, true, "no data since " + device.getLastSeenAt()
                                + " -> incident " + i.getId() + " opened");
                        log.warn("Device silent deviceId={} rule={} incident={}", device.getId(),
                                rule.getId(), i.getId());
                    }
                } else if (open != null) {
                    open.setStatus("RESOLVED");
                    open.setResolvedAt(now);
                    open.setOpenFlag(null);
                    incidentRepository.save(open);
                    record(device, rule, false, "device reporting again -> incident " + open.getId()
                            + " auto-resolved");
                    log.info("Device back deviceId={} incident={} auto-resolved", device.getId(), open.getId());
                }
            }
        }
    }

    private void record(Device device, Rule rule, boolean matched, String reason) {
        RuleEvaluation ev = new RuleEvaluation();
        ev.setDeviceId(device.getId());
        ev.setRuleId(rule.getId());
        ev.setMatched(matched);
        ev.setReason(reason.length() > 250 ? reason.substring(0, 250) : reason);
        evaluationRepository.save(ev);
    }
}