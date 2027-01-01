package com.pena.community.repository;

import com.pena.community.entity.Knowledge;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface KnowledgeRepository
        extends JpaRepository<Knowledge, Long> {

    List<Knowledge> findByCategoryOrderByCreatedAtDesc(String category);

    List<Knowledge> findAllByOrderByCreatedAtDesc();

    List<Knowledge> findByAuthorIdOrderByCreatedAtDesc(
            Long authorId);

    List<Knowledge>
    findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(
            String title);
}