package com.zhuofeng.ai_consult_backend.repository;

import com.zhuofeng.ai_consult_backend.model.QuestionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface QuestionCategoryRepository extends JpaRepository<QuestionCategory, Long> {

    List<QuestionCategory> findAllByOrderByNameAsc();

    @Query("SELECT c FROM QuestionCategory c WHERE LOWER(c.keywords) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<QuestionCategory> findByKeywordContaining(@Param("keyword") String keyword);
}
