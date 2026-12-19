package com.fleet.platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.fleet.platform.entity.Rule;

@Repository
public interface RuleRepository extends JpaRepository<Rule, Long> {

    List<Rule> findByEnabledTrue();
}