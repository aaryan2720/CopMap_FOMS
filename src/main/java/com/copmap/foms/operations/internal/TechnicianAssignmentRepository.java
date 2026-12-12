package com.copmap.foms.operations.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

interface TechnicianAssignmentRepository extends JpaRepository<TechnicianAssignmentEntity, UUID> {
    Optional<TechnicianAssignmentEntity> findByWorkOrderIdAndAssignmentStatus(UUID workOrderId, String assignmentStatus);

    boolean existsByTechnicianIdAndAssignmentStatus(UUID technicianId, String assignmentStatus);
}
