package com.example.examensprojekt32.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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

    // US09 - Unik aflysningskode
    @Column(unique = true, length = 36)
    private String cancellationToken;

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

    // US09 - Generér aflysningskode inden booking gemmes
    @PrePersist
    private void generateCancellationToken() {
        if (cancellationToken == null) {
            cancellationToken = UUID.randomUUID().toString();
        }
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

    // US09 - Hent aflysningskode
    public String getCancellationToken() {
        return cancellationToken;
    }
}