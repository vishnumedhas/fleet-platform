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
@Table(name = "rules")
@Getter
@Setter
@NoArgsConstructor
public class Rule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String name;

    // THRESHOLD / EVENT_TYPE / HEARTBEAT_MISSING
    @Column(nullable = false, length = 32)
    private String type;

    @Column(name = "event_type", length = 64)
    private String eventType;

    @Column(name = "field_name", length = 64)
    private String fieldName;

    // GT, GTE, LT, LTE, EQ
    @Column(length = 8)
    private String operator;

    private Double threshold;

    @Column(name = "duration_sec")
    private Integer durationSec;

    @Column(nullable = false, length = 16)
    private String severity = "MEDIUM";

    @Column(name = "operator_name", length = 128)
    private String operatorName;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}