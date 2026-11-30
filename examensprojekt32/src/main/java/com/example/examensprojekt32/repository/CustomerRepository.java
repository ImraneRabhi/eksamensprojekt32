package com.example.examensprojekt32.repository;

import com.example.examensprojekt32.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CustomerRepository
        extends JpaRepository<Customer, Long> {

}