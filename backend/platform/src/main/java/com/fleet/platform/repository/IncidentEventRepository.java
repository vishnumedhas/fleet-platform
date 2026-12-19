package com.fleet.platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.IncidentEvent;
import com.fleet.platform.entity.IncidentEventId;

@Repository
public interface IncidentEventRepository extends JpaRepository<IncidentEvent, IncidentEventId> {

    List<IncidentEvent> findByIncidentId(Long incidentId);
}