package com.fleet.platform.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.entity.Event;
import com.fleet.platform.entity.Incident;
import com.fleet.platform.entity.IncidentEvent;
import com.fleet.platform.entity.RuleEvaluation;

import com.fleet.platform.repository.EventRepository;
import com.fleet.platform.repository.IncidentEventRepository;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.RuleEvaluationRepository;
import com.fleet.platform.service.IncidentService;
import com.fleet.platform.service.NotFoundException;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentRepository incidentRepository;
    private final IncidentEventRepository incidentEventRepository;

    private final EventRepository eventRepository;
    private final RuleEvaluationRepository evaluationRepository;
    private final IncidentService incidentService;

    @GetMapping
    public List<Incident> list() {
        return incidentRepository.findAllByOrderByOpenedAtDesc();
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        Incident incident = incidentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Incident not found: " + id));
        List<Long> eventIds = incidentEventRepository.findByIncidentId(id).stream()
                .map(IncidentEvent::getEventId).toList();
        List<Event> events = eventRepository.findByIdIn(eventIds);

        List<RuleEvaluation> evaluations = events.stream()
                .flatMap(e -> evaluationRepository.findByEventIdOrderByIdAsc(e.getId()).stream())
                .filter(ev -> ev.getRuleId().equals(incident.getRuleId()))
                .toList();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("incident", incident);
        body.put("events", events);
        body.put("evaluations", evaluations);
        return body;
    }

    @PostMapping("/{id}/ack")
    public Incident acknowledge(@PathVariable Long id) {
        return incidentService.acknowledge(id);
    }


    @PostMapping("/{id}/resolve")
    public Incident resolve(@PathVariable Long id) {
        return incidentService.resolve(id);
    }
}