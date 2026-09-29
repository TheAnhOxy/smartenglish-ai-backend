package com.englishsmart.aipractice.repository;

import com.englishsmart.aipractice.entity.RoleplayScenario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoleplayScenarioRepository extends JpaRepository<RoleplayScenario, Long> {

    List<RoleplayScenario> findByCefrLevel(String cefrLevel);

    List<RoleplayScenario> findByIsPublishedTrueOrderByIdAsc();

    @Query("SELECT s FROM RoleplayScenario s WHERE " +
            "(:cefrLevel IS NULL OR :cefrLevel = '' OR s.cefrLevel = :cefrLevel) AND " +
            "(:category IS NULL OR :category = '' OR s.category = :category) AND " +
            "(:search IS NULL OR :search = '' OR " +
            " LOWER(COALESCE(s.titleEn, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            " LOWER(COALESCE(s.titleVi, '')) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            " LOWER(COALESCE(s.partnerName, '')) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "ORDER BY s.id DESC")
    Page<RoleplayScenario> findScenariosWithFilter(
            @Param("cefrLevel") String cefrLevel,
            @Param("category") String category,
            @Param("search") String search,
            Pageable pageable);
}
