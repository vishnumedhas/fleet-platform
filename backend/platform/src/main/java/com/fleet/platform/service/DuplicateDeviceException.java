package com.fleet.platform.service;

public class DuplicateDeviceException extends RuntimeException {
    public DuplicateDeviceException(String deviceId) {
        super("Device already registered: " + deviceId);
    }
}