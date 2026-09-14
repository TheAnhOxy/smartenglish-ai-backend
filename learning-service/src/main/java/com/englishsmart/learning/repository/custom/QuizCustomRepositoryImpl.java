package com.englishsmart.learning.repository.custom;

import com.englishsmart.learning.entity.Quiz;
import com.englishsmart.learning.enums.QuizType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;

@Repository
public class QuizCustomRepositoryImpl implements QuizCustomRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public List<Quiz> searchQuizzesWithFilter(QuizType quizType, Boolean isTemplate, String tag) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<Quiz> query = cb.createQuery(Quiz.class);
        Root<Quiz> root = query.from(Quiz.class);

        List<Predicate> predicates = new ArrayList<>();

        if (quizType != null) {
            predicates.add(cb.equal(root.get("quizType"), quizType));
        }
        if (isTemplate != null) {
            predicates.add(cb.equal(root.get("isTemplate"), isTemplate));
        }

        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(cb.desc(root.get("createdAt")));

        return entityManager.createQuery(query).getResultList();
    }
}
