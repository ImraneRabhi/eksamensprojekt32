package com.example.examensprojekt32.repository;

import com.example.examensprojekt32.model.WorkingDay;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.util.Optional;

public interface WorkingDayRepository
        extends JpaRepository<WorkingDay, Long> {

    Optional<WorkingDay> findByDayOfWeek(DayOfWeek dayOfWeek);

    // US06 - Beskyttelse mod samtidige dobbeltbookinger

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM WorkingDay w WHERE w.dayOfWeek = :dayOfWeek")
    Optional<WorkingDay> findByDayOfWeekForUpdate(
            @Param("dayOfWeek") DayOfWeek dayOfWeek);
}