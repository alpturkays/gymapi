package com.virtua.gym.invoice.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

@Entity
@Table(name = "invoices")
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "invoice_status", nullable = false)
    @Enumerated(EnumType.STRING)
    private InvoiceStatus invoiceStatus;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "paid_at")
    private Instant paidAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @PrePersist
    protected void onCreate(){
        this.createdAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate(){
        this.updatedAt = Instant.now();
    }

    protected Invoice(){

    }

    public static Invoice createDraft(Long memberId, long amount, String currency, LocalDate dueDate){
        Invoice invoice = new Invoice();

        invoice.memberId = Objects.requireNonNull(memberId, "memberId is mandatory.");

        if (amount <= 0){
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }

        if (currency == null || currency.trim().length() != 3){
            throw new IllegalArgumentException("Currency must consist of 3 chars ISO code.");
        }

        invoice.amount = amount;
        invoice.currency = currency.trim().toUpperCase(Locale.ROOT);
        invoice.dueDate = Objects.requireNonNull(dueDate, "Due Date is mandatory.");
        invoice.invoiceStatus = InvoiceStatus.DRAFT;

        return invoice;
    }

    public void markPaid(Instant paidAt) {
        if (isPaid()) {
            throw new IllegalStateException("Invoice is already paid.");
        }

        this.paidAt = Objects.requireNonNull(paidAt, "paidAt is mandatory.");
        this.invoiceStatus = InvoiceStatus.PAID;
    }

    public boolean isPaid() {
        return invoiceStatus == InvoiceStatus.PAID;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public InvoiceStatus getInvoiceStatus() {
        return invoiceStatus;
    }

    public String getCurrency() {
        return currency;
    }

    public long getAmount() {
        return amount;
    }

    public Long getMemberId() {
        return memberId;
    }

    public Long getId() {
        return id;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
