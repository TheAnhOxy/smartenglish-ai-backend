package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Word;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface WordRepository extends JpaRepository<Word, Long>, JpaSpecificationExecutor<Word> {

    Optional<Word> findByWordIgnoreCase(String word);
    Optional<Word> findFirstByWordIgnoreCase(String word);

    /**
     * Kiểm tra tồn tại của từ vựng với cùng từ loại (case-insensitive).
     * Dùng @Query vì partOfSpeech là enum, Spring Data không thể tự sinh IgnoreCase cho enum.
     */
    @Query("SELECT COUNT(w) > 0 FROM Word w WHERE UPPER(w.word) = UPPER(:word) AND UPPER(CAST(w.partOfSpeech AS string)) = UPPER(:partOfSpeech) AND w.deletedAt IS NULL")
    boolean existsByWordAndPartOfSpeechIgnoreCase(@Param("word") String word, @Param("partOfSpeech") String partOfSpeech);

    /**
     * Truy vấn nhanh danh sách từ đã tồn tại trong CSDL theo lô (Batch Duplicate Check)
     */
    @Query("SELECT LOWER(w.word) FROM Word w WHERE LOWER(w.word) IN :words AND w.deletedAt IS NULL")
    java.util.List<String> findExistingWordsLower(@Param("words") java.util.Collection<String> words);


    @Query(value = "SELECT DISTINCT w FROM Word w " +
           "LEFT JOIN FETCH w.topic t " +
           "LEFT JOIN w.meanings m " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "LOWER(w.word) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "(LENGTH(TRIM(w.word)) >= 3 AND LOWER(:search) LIKE LOWER(CONCAT('%', TRIM(w.word), '%'))) OR " +
           "LOWER(m.meaningVi) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(w.ipaUs) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(t.nameVi) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(t.nameEn) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:partOfSpeech IS NULL OR :partOfSpeech = '' OR UPPER(CAST(w.partOfSpeech AS string)) = UPPER(:partOfSpeech)) " +
           "AND (:topicId IS NULL OR t.id = :topicId) " +
           "AND ((:trash = true AND w.deletedAt IS NOT NULL) OR (:trash = false AND w.deletedAt IS NULL))",
           countQuery = "SELECT COUNT(DISTINCT w) FROM Word w " +
           "LEFT JOIN w.topic t " +
           "LEFT JOIN w.meanings m " +
           "WHERE (:search IS NULL OR :search = '' OR " +
           "LOWER(w.word) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "(LENGTH(TRIM(w.word)) >= 3 AND LOWER(:search) LIKE LOWER(CONCAT('%', TRIM(w.word), '%'))) OR " +
           "LOWER(m.meaningVi) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(w.ipaUs) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(t.nameVi) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
           "LOWER(t.nameEn) LIKE LOWER(CONCAT('%', :search, '%'))) " +
           "AND (:partOfSpeech IS NULL OR :partOfSpeech = '' OR UPPER(CAST(w.partOfSpeech AS string)) = UPPER(:partOfSpeech)) " +
           "AND (:topicId IS NULL OR t.id = :topicId) " +
           "AND ((:trash = true AND w.deletedAt IS NOT NULL) OR (:trash = false AND w.deletedAt IS NULL))")
    Page<Word> searchWords(
            @Param("search") String search,
            @Param("partOfSpeech") String partOfSpeech,
            @Param("topicId") Long topicId,
            @Param("trash") boolean trash,
            Pageable pageable
    );

    @Query("SELECT COUNT(w) FROM Word w WHERE w.deletedAt IS NOT NULL")
    long countTrash();
}
