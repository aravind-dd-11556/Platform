package com.platform.repository.comment;

import com.platform.model.entity.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    Page<Comment> findByTenantIdAndEntityIdAndRecordIdAndStatusNotOrderByCreatedAtDesc(
            Long tenantId, Long entityId, Long recordId, String status, Pageable pageable);

    Optional<Comment> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    long countByTenantIdAndEntityIdAndRecordIdAndStatusNot(
            Long tenantId, Long entityId, Long recordId, String status);
}
