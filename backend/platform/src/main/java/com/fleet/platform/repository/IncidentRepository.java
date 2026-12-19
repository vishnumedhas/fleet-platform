package com.fleet.platform.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Incident;

@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {

    // the single open incident for a key (open_flag = 1)
    Optional<Incident> findByDedupeKeyAndOpenFlag(String dedupeKey, Byte openFlag);

    List<Incident> findAllByOrderByOpenedAtDesc();


    long countByStatus(String status);
    
    long countByOpenFlag(Byte openFlag);
}