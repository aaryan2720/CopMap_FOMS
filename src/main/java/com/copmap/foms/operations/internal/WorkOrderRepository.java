package com.copmap.foms.operations.internal;

import com.copmap.foms.operations.WorkOrderStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface WorkOrderRepository extends JpaRepository<WorkOrderEntity, UUID> {

    @Query("""
            SELECT wo FROM WorkOrderEntity wo
            WHERE (:zoneId IS NULL OR wo.zoneId = :zoneId)
              AND (:status IS NULL OR wo.status = :status)
            """)
    Page<WorkOrderEntity> search(
            @Param("zoneId") UUID zoneId,
            @Param("status") WorkOrderStatus status,
            Pageable pageable
    );
}
