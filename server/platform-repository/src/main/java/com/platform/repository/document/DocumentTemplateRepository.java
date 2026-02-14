package com.platform.repository.document;

import com.platform.model.entity.DocumentTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentTemplateRepository extends JpaRepository<DocumentTemplate, Long> {

    Optional<DocumentTemplate> findByIdAndTenantIdAndStatusNot(Long id, Long tenantId, String status);

    List<DocumentTemplate> findAllByTenantIdAndStatusNot(Long tenantId, String status);

    boolean existsByTenantIdAndNameAndStatusNot(Long tenantId, String name, String status);

    boolean existsByTenantIdAndNameAndIdNotAndStatusNot(Long tenantId, String name, Long id, String status);
}
