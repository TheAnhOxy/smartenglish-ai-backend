package com.englishsmart.aipractice.repository;

import com.englishsmart.aipractice.entity.RoleplayScenario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoleplayScenarioRepository extends JpaRepository<RoleplayScenario, Long> {

    List<RoleplayScenario> findByCefrLevel(String cefrLevel);
}
