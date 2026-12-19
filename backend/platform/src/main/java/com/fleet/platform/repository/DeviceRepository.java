package com.fleet.platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Device;

@Repository
public interface DeviceRepository extends JpaRepository<Device, String> {
}