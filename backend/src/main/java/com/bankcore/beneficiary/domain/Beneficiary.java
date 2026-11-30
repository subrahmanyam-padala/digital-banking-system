package com.bankcore.beneficiary.domain;

import com.bankcore.account.domain.Account;
import com.bankcore.customer.domain.CustomerProfile;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "beneficiaries")
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private CustomerProfile customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "destination_account_id", nullable = false)
    private Account destinationAccount;

    @Column(name = "nickname", nullable = false, length = 80)
    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BeneficiaryStatus status = BeneficiaryStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Beneficiary() {
    }

    public Beneficiary(CustomerProfile customer, Account destinationAccount, String nickname) {
        this.customer = customer;
        this.destinationAccount = destinationAccount;
        this.nickname = nickname;
        this.status = BeneficiaryStatus.ACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public CustomerProfile getCustomer() { return customer; }
    public Account getDestinationAccount() { return destinationAccount; }
    public String getNickname() { return nickname; }
    public BeneficiaryStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void updateNickname(String nickname) {
        this.nickname = nickname;
    }

    public void deactivate() {
        this.status = BeneficiaryStatus.INACTIVE;
    }

    public void activate() {
        this.status = BeneficiaryStatus.ACTIVE;
    }
}
