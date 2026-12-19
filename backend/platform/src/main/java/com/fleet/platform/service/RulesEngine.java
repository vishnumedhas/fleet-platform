package com.fleet.platform.service;

import java.util.List;

import org.springframework.stereotype.Service;


import com.fleet.platform.entity.Event;
import com.fleet.platform.entity.Incident;
import com.fleet.platform.entity.IncidentEvent;
import com.fleet.platform.entity.Rule;
import com.fleet.platform.entity.RuleEvaluation;
import com.fleet.platform.repository.IncidentEventRepository;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.NotificationRepository;
import com.fleet.platform.repository.RuleEvaluationRepository;

import com.fleet.platform.repository.RuleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.fleet.platform.entity.Notification;

@Service
@RequiredArgsConstructor
@Slf4j
public class RulesEngine {

    private final RuleRepository ruleRepository;
    private final IncidentRepository incidentRepository;
    private final IncidentEventRepository incidentEventRepository;
    private final RuleEvaluationRepository evaluationRepository;
    private final NotificationRepository notificationRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();


    /** Called inside the worker's transaction for one event. */
    public void evaluate(Event event) {
        List<Rule> rules = ruleRepository.findByEnabledTrue();
        for (Rule rule : rules) {
            if ("HEARTBEAT_MISSING".equals(rule.getType())) {
                continue; // handled by the heartbeat checker later
            }
            if (rule.getEventType() != null && !rule.getEventType().equals(event.getType())) {
                record(event, rule, false, "skipped: event type " + event.getType()
                        + " != " + rule.getEventType());
                continue;
            }
            if ("THRESHOLD".equals(rule.getType())) {
                evaluateThreshold(event, rule);
            } else if ("EVENT_TYPE".equals(rule.getType())) {
                openOrUpdate(event, rule, "event type " + event.getType() + " reported");

            }
        }
    }

    private void evaluateThreshold(Event event, Rule rule) {
        Double value = readNumber(event.getPayload(), rule.getFieldName());
        if (value == null) {
            record(event, rule, false, "no numeric field '" + rule.getFieldName() + "' in payload");
            return;
        }
        boolean hit = compare(value, rule.getOperator(), rule.getThreshold());
        String text = rule.getFieldName() + " " + value + " " + rule.getOperator() + " " + rule.getThreshold();
        if (hit) {
            openOrUpdate(event, rule, text);
        } else {
            record(event, rule, false, text + " -> not matched");

        }
    }

    private void openOrUpdate(Event event, Rule rule, String detail) {
        String key = rule.getId() + ":" + event.getDeviceId();
        Incident incident = incidentRepository.findByDedupeKeyAndOpenFlag(key, (byte) 1).orElse(null);

        if (incident == null) {
            incident = new Incident();
            incident.setRuleId(rule.getId());
            incident.setDeviceId(event.getDeviceId());
            incident.setSeverity(rule.getSeverity());
            incident.setTitle(rule.getName() + " on " + event.getDeviceId());
            incident.setDedupeKey(key);
            incident.setLastEventAt(event.getEventTime());
            // If another worker opened it first, the unique key throws and the worker retries this event,
            // which will then find the open incident and update it.
            incident = incidentRepository.saveAndFlush(incident);
            link(incident, event);

            // NEW: outbox row, saved in the same transaction as the incident
            Notification note = new Notification();
            note.setIncidentId(incident.getId());
            notificationRepository.save(note);

            record(event, rule, true, detail + " -> matched, incident " + incident.getId() + " opened");
            log.info("Incident opened id={} rule={} deviceId={}", incident.getId(), rule.getId(),
                    event.getDeviceId());
            return;
        }

        incident.setOccurrenceCount(incident.getOccurrenceCount() + 1);
        if (incident.getLastEventAt() == null || event.getEventTime().isAfter(incident.getLastEventAt())) {
            incident.setLastEventAt(event.getEventTime());
        }
        incidentRepository.save(incident);
        link(incident, event);
        record(event, rule, true, detail + " -> matched, incident " + incident.getId()
                + " updated (count " + incident.getOccurrenceCount() + ")");
    }

    private void link(Incident incident, Event event) {
        incidentEventRepository.save(new IncidentEvent(incident.getId(), event.getId()));
    }

    private void record(Event event, Rule rule, boolean matched, String reason) {
        RuleEvaluation ev = new RuleEvaluation();
        ev.setEventId(event.getId());
        ev.setDeviceId(event.getDeviceId());
        ev.setRuleId(rule.getId());
        ev.setMatched(matched);
        ev.setReason(reason.length() > 250 ? reason.substring(0, 250) : reason);
        evaluationRepository.save(ev);
    }


    private Double readNumber(String payload, String field) {
        if (payload == null || field == null) return null;
        try {
            JsonNode node = objectMapper.readTree(payload).get(field);
            return (node != null && node.isNumber()) ? node.asDouble() : null;
        } catch (Exception e) {
            return null;
        }
    }

    private boolean compare(double value, String op, Double threshold) {
        if (threshold == null || op == null) return false;
        return switch (op) {
            case "GT" -> value > threshold;
            case "GTE" -> value >= threshold;

            case "LT" -> value < threshold;
            case "LTE" -> value <= threshold;
            case "EQ" -> value == threshold;
            default -> false;
        };
    }
}