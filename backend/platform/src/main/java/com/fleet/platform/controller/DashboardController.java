package com.fleet.platform.controller;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.dto.EventView;
import com.fleet.platform.repository.DeviceRepository;
import com.fleet.platform.repository.EventRepository;
import com.fleet.platform.repository.IncidentRepository;
import com.fleet.platform.repository.NotificationRepository;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class DashboardController {

    private final EventRepository eventRepository;
    private final IncidentRepository incidentRepository;
    private final DeviceRepository deviceRepository;
    private final NotificationRepository notificationRepository;

    @GetMapping("/events/recent")
    public List<EventView> recentEvents() {
        return eventRepository.findTop50ByOrderByIdDesc().stream().map(EventView::from).toList();
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() {
        Map<String, Object> s = new LinkedHashMap<>();
        s.put("eventsLastMinute", eventRepository.countByReceivedAtAfter(Instant.now().minusSeconds(60)));
        s.put("backlogPending", eventRepository.countByStatus("PENDING"));
        s.put("eventsDead", eventRepository.countByStatus("DEAD"));
        s.put("openIncidents", incidentRepository.countByOpenFlag((byte) 1));
        s.put("devicesOnline", deviceRepository.countByStatus("ONLINE"));
        s.put("devicesOffline", deviceRepository.countByStatus("OFFLINE"));
        s.put("notificationsPending", notificationRepository.countByStatus("PENDING"));
        s.put("notificationsFailed", notificationRepository.countByStatus("FAILED"));
        return s;
    }
}