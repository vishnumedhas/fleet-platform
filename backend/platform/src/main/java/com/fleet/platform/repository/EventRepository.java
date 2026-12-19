package com.fleet.platform.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


import com.fleet.platform.entity.Event;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    boolean existsByDeviceIdAndEventId(String deviceId, String eventId);

    long countByStatus(String status);
    
    @Query(value = "SELECT * FROM events WHERE status = 'PENDING' ORDER BY id LIMIT 50 FOR UPDATE SKIP LOCKED",
            nativeQuery = true)
    List<Event> claimPending();

    @Modifying
    @Query(value = "UPDATE events SET status = 'PENDING', locked_until = NULL "
            + "WHERE status = 'PROCESSING' AND locked_until < :now", nativeQuery = true)
    int releaseExpiredLeases(@Param("now") Instant now);
    
    List<Event> findByIdIn(java.util.Collection<Long> ids);
    
    java.util.List<Event> findTop50ByOrderByIdDesc();

    long countByReceivedAtAfter(java.time.Instant since);
}