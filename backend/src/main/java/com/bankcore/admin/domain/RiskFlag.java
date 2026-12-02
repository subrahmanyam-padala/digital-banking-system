package com.bankcore.admin.domain;

import com.bankcore.customer.domain.CustomerProfile;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "risk_flags")
public class RiskFlag {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transfer_reference", nullable = false, length = 40)
    private String transferReference;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile customer;

    @Column(name = "rule_name", nullable = false, length = 80)
    private String ruleName;

    @Column(name = "reason", nullable = false, length = 255)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RiskFlagStatus status = RiskFlagStatus.OPEN;

    @Column(name = "reviewed_by", length = 180)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected RiskFlag() {
    }

    public RiskFlag(String transferReference, CustomerProfile customer, String ruleName, String reason) {
        this.transferReference = transferReference;
        this.customer = customer;
        this.ruleName = ruleName;
        this.reason = reason;
        this.status = RiskFlagStatus.OPEN;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public void markReviewed(String adminEmail) {
        this.status = RiskFlagStatus.REVIEWED;
        this.reviewedBy = adminEmail;
        this.reviewedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTransferReference() { return transferReference; }
    public CustomerProfile getCustomer() { return customer; }
    public String getRuleName() { return ruleName; }
    public String getReason() { return reason; }
    public RiskFlagStatus getStatus() { return status; }
    public String getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
