package com.bankcore.account.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "account_audit_logs")
public class AccountAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @Column(name = "event_type", nullable = false, length = 50)
    private String eventType;

    @Column(name = "amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "currency", nullable = false, length = 3)
    private String currency;

    @Column(name = "performed_by", nullable = false, length = 180)
    private String performedBy;

    @Column(name = "details", length = 255)
    private String details;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AccountAuditLog() {
    }

    public AccountAuditLog(
            Account account,
            String eventType,
            BigDecimal amount,
            String currency,
            String performedBy,
            String details) {
        this.account = account;
        this.eventType = eventType;
        this.amount = amount;
        this.currency = currency;
        this.performedBy = performedBy;
        this.details = details;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Account getAccount() { return account; }
    public String getEventType() { return eventType; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrency() { return currency; }
    public String getPerformedBy() { return performedBy; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}
