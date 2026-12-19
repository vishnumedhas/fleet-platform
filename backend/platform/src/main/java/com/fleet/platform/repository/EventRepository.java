package com.fleet.platform.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Event;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    boolean existsByDeviceIdAndEventId(String deviceId, String eventId);

    long countByStatus(String status);
}