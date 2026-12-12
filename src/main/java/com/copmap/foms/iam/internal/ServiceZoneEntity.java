package com.copmap.foms.iam.internal;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "service_zones")
public class ServiceZoneEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(name = "region_code", nullable = false, unique = true)
    private String regionCode;

    @Column(name = "center_lat")
    private BigDecimal centerLat;

    @Column(name = "center_lng")
    private BigDecimal centerLng;

    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getRegionCode() { return regionCode; }
}
