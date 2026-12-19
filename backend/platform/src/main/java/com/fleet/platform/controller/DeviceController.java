package com.fleet.platform.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fleet.platform.dto.DeviceRegisterRequest;
import com.fleet.platform.dto.DeviceRegisterResponse;
import com.fleet.platform.dto.DeviceView;
import com.fleet.platform.repository.DeviceRepository;
import com.fleet.platform.service.DeviceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;
    private final DeviceRepository deviceRepository;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceRegisterResponse register(@Valid @RequestBody DeviceRegisterRequest request) {
        return deviceService.register(request);
    }

    @GetMapping
    public List<DeviceView> list() {
        return deviceRepository.findAll().stream().map(DeviceView::from).toList();
    }
}