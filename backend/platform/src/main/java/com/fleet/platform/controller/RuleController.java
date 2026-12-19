package com.fleet.platform.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.dto.RuleRequest;
import com.fleet.platform.entity.Rule;
import com.fleet.platform.repository.RuleRepository;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleRepository ruleRepository;

    @GetMapping
    public List<Rule> list() {
        return ruleRepository.findAll();
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody RuleRequest req) {
        String problem = check(req);
        if (problem != null) {
            return ResponseEntity.badRequest().body(Map.of("error", problem));
        }
        Rule r = new Rule();
        r.setName(req.getName());
        r.setType(req.getType());
        r.setEventType(req.getEventType());
        r.setFieldName(req.getFieldName());
        r.setOperator(req.getOperator());
        r.setThreshold(req.getThreshold());
        r.setDurationSec(req.getDurationSec());
        r.setSeverity(req.getSeverity() == null ? "MEDIUM" : req.getSeverity());
        r.setOperatorName(req.getOperatorName());
        return ResponseEntity.status(HttpStatus.CREATED).body(ruleRepository.save(r));
    }

    @PatchMapping("/{id}/enabled/{value}")
    public ResponseEntity<?> setEnabled(@PathVariable Long id, @PathVariable boolean value) {
        return ruleRepository.findById(id).map(r -> {
            r.setEnabled(value);
            return ResponseEntity.ok((Object) ruleRepository.save(r));
        }).orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", "Rule not found")));
    }

    private String check(RuleRequest r) {
        switch (r.getType()) {
            case "THRESHOLD":
                if (r.getFieldName() == null || r.getOperator() == null || r.getThreshold() == null)
                    return "THRESHOLD rule needs fieldName, operator and threshold";
                break;
            case "EVENT_TYPE":
                if (r.getEventType() == null || r.getEventType().isBlank())
                    return "EVENT_TYPE rule needs eventType";
                break;
            case "HEARTBEAT_MISSING":
                if (r.getDurationSec() == null || r.getDurationSec() <= 0)
                    return "HEARTBEAT_MISSING rule needs durationSec > 0";
                break;
            default:
                return "Unknown rule type";
        }
        return null;
    }
}