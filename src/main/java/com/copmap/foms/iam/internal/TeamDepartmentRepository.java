package com.copmap.foms.iam.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface TeamDepartmentRepository extends JpaRepository<TeamDepartmentEntity, UUID> {
}
