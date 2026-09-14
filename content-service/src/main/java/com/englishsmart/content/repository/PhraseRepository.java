package com.englishsmart.content.repository;

import com.englishsmart.content.entity.Phrase;
import com.englishsmart.content.entity.Word;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PhraseRepository extends JpaRepository<Phrase, Long> {

    List<Phrase> findByAnchorWord(Word word);
}
