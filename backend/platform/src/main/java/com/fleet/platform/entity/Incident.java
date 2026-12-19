package com.fleet.platform.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "incidents")

@Getter
@Setter
@NoArgsConstructor
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "rule_id", nullable = false)
    private Long ruleId;

    @Column(name = "device_id", nullable = false, length = 64)
    private String deviceId;

    // OPEN / ACKNOWLEDGED / RESOLVED

    @Column(nullable = false, length = 16)
    private String status = "OPEN";

    @Column(nullable = false, length = 16)
    private String severity;

    @Column(nullable = false, length = 256)
    private String title;

    @Column(name = "dedupe_key", nullable = false, length = 128)
    private String dedupeKey;

    // 1 while the incident is not resolved, NULL once resolved
    @Column(name = "open_flag")
    private Byte openFlag = 1;


    @Column(name = "occurrence_count", nullable = false)
    private int occurrenceCount = 1;

    @Column(name = "opened_at", nullable = false, updatable = false)
    private Instant openedAt = Instant.now();

    @Column(name = "acknowledged_at")
    private Instant acknowledgedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "last_event_at")
    private Instant lastEventAt;
}