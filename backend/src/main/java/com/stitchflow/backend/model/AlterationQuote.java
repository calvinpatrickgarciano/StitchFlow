package com.stitchflow.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
    name = "alteration_quotes",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_alteration_quote_request",
        columnNames = "request_id"
    )
)
public class AlterationQuote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id", nullable = false, unique = true)
    private AlterationRequest request;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "issued_by", nullable = false)
    private AppUser issuedBy;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(length = 1000)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private QuoteDecision decision = QuoteDecision.PENDING;

    @Column(nullable = false, updatable = false)
    private Instant issuedAt = Instant.now();

    private Instant decisionAt;

    public Long getId() {
        return id;
    }

    public AlterationRequest getRequest() {
        return request;
    }

    public void setRequest(AlterationRequest request) {
        this.request = request;
    }

    public AppUser getIssuedBy() {
        return issuedBy;
    }

    public void setIssuedBy(AppUser issuedBy) {
        this.issuedBy = issuedBy;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public QuoteDecision getDecision() {
        return decision;
    }

    public void setDecision(QuoteDecision decision) {
        this.decision = decision;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getDecisionAt() {
        return decisionAt;
    }

    public void setDecisionAt(Instant decisionAt) {
        this.decisionAt = decisionAt;
    }
}
