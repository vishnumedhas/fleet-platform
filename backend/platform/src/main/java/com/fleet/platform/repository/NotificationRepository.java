package com.fleet.platform.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Notification;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByIdAsc(String status, Instant now);

    long countByStatus(String status);

    List<Notification> findTop100ByOrderByIdDesc();

}