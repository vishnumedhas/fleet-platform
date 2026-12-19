package com.fleet.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RuleRequest {

    @NotBlank
    private String name;

    @NotBlank
    @Pattern(regexp = "THRESHOLD|EVENT_TYPE|HEARTBEAT_MISSING")

    private String type;

    private String eventType;
    private String fieldName;

    @Pattern(regexp = "GT|GTE|LT|LTE|EQ", message = "must be GT, GTE, LT, LTE or EQ")
    private String operator;

    private Double threshold;
    private Integer durationSec;

    @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL")
    private String severity = "MEDIUM";

    private String operatorName;
}