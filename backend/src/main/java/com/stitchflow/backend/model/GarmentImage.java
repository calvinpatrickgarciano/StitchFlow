package com.stitchflow.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "garment_images")
public class GarmentImage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false)
    private AlterationRequest request;

    @Column(nullable = false, length = 300)
    private String cloudinaryPublicId;

    @Column(nullable = false, length = 1500)
    private String secureUrl;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public AlterationRequest getRequest() { return request; }
    public void setRequest(AlterationRequest request) { this.request = request; }
    public String getCloudinaryPublicId() { return cloudinaryPublicId; }
    public void setCloudinaryPublicId(String value) { this.cloudinaryPublicId = value; }
    public String getSecureUrl() { return secureUrl; }
    public void setSecureUrl(String value) { this.secureUrl = value; }
    public Instant getCreatedAt() { return createdAt; }
}
