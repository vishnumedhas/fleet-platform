package com.fleet.platform.service;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fleet.platform.entity.Incident;
import com.fleet.platform.repository.IncidentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentService {

    private final IncidentRepository incidentRepository;

    @Transactional
    public Incident acknowledge(Long id) {
        Incident i = incidentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Incident not found: " + id));
        if (!"OPEN".equals(i.getStatus())) {
            throw new IllegalStateTransitionException(
                    "Cannot acknowledge an incident that is " + i.getStatus());
        }
        i.setStatus("ACKNOWLEDGED");
        i.setAcknowledgedAt(Instant.now());
        log.info("Incident acknowledged id={}", id);
        return incidentRepository.save(i);
    }

    @Transactional
    public Incident resolve(Long id) {
        Incident i = incidentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Incident not found: " + id));
        if ("RESOLVED".equals(i.getStatus())) {
            throw new IllegalStateTransitionException("Incident is already resolved");
        }
        i.setStatus("RESOLVED");
        i.setResolvedAt(Instant.now());
        i.setOpenFlag(null); // frees the dedupe slot so a new incident can open
        log.info("Incident resolved id={}", id);
        return incidentRepository.save(i);
    }
}