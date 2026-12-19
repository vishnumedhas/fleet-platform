package com.fleet.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeviceRegisterRequest {

    @NotBlank
    @Size(max = 64)
    private String deviceId;

    @NotBlank
    @Size(max = 128)
    private String name;

    @Size(max = 128)
    private String location;
}