package com.example.examensprojekt32.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.math.BigDecimal;

@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime startTime;

    @Column(nullable = false)
    private LocalDateTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToMany
    @JoinTable(
            name = "booking_treatment",
            joinColumns = @JoinColumn(name = "booking_id"),
            inverseJoinColumns = @JoinColumn(name = "treatment_id"),
            uniqueConstraints = @UniqueConstraint(
                    columnNames = {"booking_id", "treatment_id"}
            )
    )
    private List<Treatment> treatments = new ArrayList<>();

    // US10 - Betaling af bookinggebyr
    @Column(precision = 10, scale = 2)
    private BigDecimal paidFee;

    private LocalDateTime paidAt;


    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    public Booking() {
    }

    public Booking(LocalDateTime startTime,
                   LocalDateTime endTime,
                   BookingStatus status) {

        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
    }

    public Booking(LocalDateTime startTime,
                   LocalDateTime endTime,
                   BookingStatus status,
                   Customer customer,
                   List<Treatment> treatments) {

        this.startTime = startTime;
        this.endTime = endTime;
        this.status = status;
        this.customer = customer;
        this.treatments = new ArrayList<>(treatments);
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public void setStatus(BookingStatus status) {
        this.status = status;
    }

    public Customer getCustomer() {
        return customer;
    }

    public List<Treatment> getTreatments() {
        return treatments;
    }

    public BigDecimal getPaidFee() {
        return paidFee;
    }

    public LocalDateTime getPaidAt(){
        return paidAt;
    }


    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    // US10 - Markér bookingen som betalt

    public void markAsPaid(BigDecimal fee,
                           PaymentMethod paymentMethod,
                           LocalDateTime paidAt) {

        if (this.paidAt != null) {
            throw new IllegalArgumentException(
                    "Bookingen er allerede betalt.");
        }

        if (fee == null || fee.signum() <= 0) {
            throw new IllegalArgumentException(
                    "Gebyret skal være større end 0.");
        }

        if (paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Du skal vælge en betalingsmetode.");
        }

        this.paidFee = fee;
        this.paymentMethod = paymentMethod;
        this.paidAt = paidAt;
        this.status = BookingStatus.CONFIRMED;
    }
}