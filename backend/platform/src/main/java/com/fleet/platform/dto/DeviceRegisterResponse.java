package com.fleet.platform.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DeviceRegisterResponse {
    private String deviceId;
    private String name;
    private String location;
    private String apiKey;
}