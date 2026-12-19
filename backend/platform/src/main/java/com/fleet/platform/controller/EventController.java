package com.fleet.platform.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.dto.EventBatchRequest;
import com.fleet.platform.dto.EventResult;
import com.fleet.platform.entity.Device;
import com.fleet.platform.service.EventIngestionService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventIngestionService ingestionService;

    @PostMapping
    public ResponseEntity<?> ingest(
            @RequestHeader(value = "X-API-Key", required = false) String apiKey,
            @RequestBody EventBatchRequest request) {

        Device device = ingestionService.authenticate(apiKey);
        ingestionService.checkCapacity();

        if (request.getEvents() == null || request.getEvents().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "events must be a non-empty list"));
        }
        if (request.getEvents().size() > EventIngestionService.MAX_BATCH_SIZE) {
            return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                    .body(Map.of("error", "Batch too large, max " + EventIngestionService.MAX_BATCH_SIZE));
        }

        List<EventResult> results = ingestionService.ingest(device, request);
        return ResponseEntity.accepted().body(Map.of("results", results));
    }
}