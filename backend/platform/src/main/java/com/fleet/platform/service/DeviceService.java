package com.fleet.platform.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fleet.platform.dto.DeviceRegisterRequest;
import com.fleet.platform.dto.DeviceRegisterResponse;
import com.fleet.platform.entity.Device;
import com.fleet.platform.repository.DeviceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public DeviceRegisterResponse register(DeviceRegisterRequest request) {
        if (deviceRepository.existsById(request.getDeviceId())) {
            throw new DuplicateDeviceException(request.getDeviceId());
        }

        String apiKey = generateApiKey();

        Device device = new Device();
        device.setId(request.getDeviceId());
        device.setName(request.getName());
        device.setLocation(request.getLocation());
        device.setApiKeyHash(hash(apiKey));
        deviceRepository.save(device);

        log.info("Device registered deviceId={} name={}", device.getId(), device.getName());
        return new DeviceRegisterResponse(device.getId(), device.getName(), device.getLocation(), apiKey);
    }

    public static String hash(String apiKey) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(apiKey.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private String generateApiKey() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}