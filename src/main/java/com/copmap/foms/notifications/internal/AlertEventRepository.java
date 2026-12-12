package com.copmap.foms.notifications.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface AlertEventRepository extends JpaRepository<AlertEventEntity, UUID> {
}
