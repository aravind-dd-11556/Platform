package com.platform.repository.data;

import com.platform.model.entity.DataEntityAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DataEntityAuditRepository extends JpaRepository<DataEntityAudit, Long> {

    List<DataEntityAudit> findByTenantIdAndRecordIdOrderByChangedAtDesc(
            Long tenantId, Long recordId);
}
