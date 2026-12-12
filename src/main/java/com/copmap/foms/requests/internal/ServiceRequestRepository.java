package com.copmap.foms.requests.internal;

import com.copmap.foms.requests.RequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

interface ServiceRequestRepository extends JpaRepository<ServiceRequestEntity, UUID> {

    @Query("""
            SELECT sr FROM ServiceRequestEntity sr
            WHERE (:zoneId IS NULL OR sr.zoneId = :zoneId)
              AND (:status IS NULL OR sr.status = :status)
            """)
    Page<ServiceRequestEntity> search(
            @Param("zoneId") UUID zoneId,
            @Param("status") RequestStatus status,
            Pageable pageable
    );
}
