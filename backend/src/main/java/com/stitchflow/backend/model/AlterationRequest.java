package com.stitchflow.backend.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "alteration_requests")
public class AlterationRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private AppUser customer;

    @Column(nullable = false, length = 120)
    private String clothingType;

    @Column(nullable = false, length = 1000)
    private String instructions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private AlterationRequestStatus status = AlterationRequestStatus.SUBMITTED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Version
    private Long version;

    @OneToMany(mappedBy = "request", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<GarmentImage> images = new ArrayList<>();

    public void addImage(GarmentImage image) {
        image.setRequest(this);
        images.add(image);
    }

    public Long getId() { return id; }
    public AppUser getCustomer() { return customer; }
    public void setCustomer(AppUser customer) { this.customer = customer; }
    public String getClothingType() { return clothingType; }
    public void setClothingType(String clothingType) { this.clothingType = clothingType; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public AlterationRequestStatus getStatus() { return status; }
    public void setStatus(AlterationRequestStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public List<GarmentImage> getImages() { return images; }
}
