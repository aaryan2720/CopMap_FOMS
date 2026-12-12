package com.copmap.foms.iam.internal;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "teams_departments")
public class TeamDepartmentEntity {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false, unique = true)
    private String code;

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getCode() { return code; }
}
