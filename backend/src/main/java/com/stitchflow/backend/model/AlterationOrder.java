package com.stitchflow.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
    name = "alteration_orders",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_alteration_order_request", columnNames = "request_id"),
        @UniqueConstraint(name = "uk_alteration_order_quote", columnNames = "quote_id")
    }
)
public class AlterationOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private AlterationRequest request;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "quote_id", nullable = false, unique = true)
    private AlterationQuote quote;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AlterationOrderStatus status = AlterationOrderStatus.AWAITING_DROP_OFF;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Version
    private Long version;

    public Long getId() {
        return id;
    }

    public AlterationRequest getRequest() {
        return request;
    }

    public void setRequest(AlterationRequest request) {
        this.request = request;
    }

    public AlterationQuote getQuote() {
        return quote;
    }

    public void setQuote(AlterationQuote quote) {
        this.quote = quote;
    }

    public AlterationOrderStatus getStatus() {
        return status;
    }

    public void setStatus(AlterationOrderStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
