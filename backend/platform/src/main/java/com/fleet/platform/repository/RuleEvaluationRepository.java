package com.fleet.platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.RuleEvaluation;

@Repository
public interface RuleEvaluationRepository extends JpaRepository<RuleEvaluation, Long> {

    List<RuleEvaluation> findTop100ByDeviceIdOrderByIdDesc(String deviceId);

    List<RuleEvaluation> findByEventIdOrderByIdAsc(Long eventId);
}