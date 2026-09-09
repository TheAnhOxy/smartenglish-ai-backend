package com.englishsmart.content.repository;

import com.englishsmart.content.entity.WordMeaning;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WordMeaningRepository extends JpaRepository<WordMeaning, Long> {
    List<WordMeaning> findByWordId(Long wordId);
}
