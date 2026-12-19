package com.fleet.platform.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Device;

@Repository
public interface DeviceRepository extends JpaRepository<Device, String> {

    Optional<Device> findByApiKeyHash(String apiKeyHash);
    
    java.util.List<Device> findByLastSeenAtIsNotNull();
    
    long countByStatus(String status);
}