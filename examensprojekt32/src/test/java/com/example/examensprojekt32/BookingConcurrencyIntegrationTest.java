package com.example.examensprojekt32;

import com.example.examensprojekt32.dto.BookingRequest;
import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.model.Treatment;
import com.example.examensprojekt32.repository.BookingRepository;
import com.example.examensprojekt32.repository.CustomerRepository;
import com.example.examensprojekt32.repository.TreatmentRepository;
import com.example.examensprojekt32.service.AvailabilityService;
import com.example.examensprojekt32.service.BookingService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("mysql-test")
@EnabledIfSystemProperty(named = "mysqlTests", matches = "true")
class BookingConcurrencyIntegrationTest {

    @Autowired private BookingService bookingService;
    @Autowired private BookingRepository bookingRepository;
    @Autowired private CustomerRepository customerRepository;
    @Autowired private TreatmentRepository treatmentRepository;
    @Autowired private AvailabilityService availabilityService;

    @Test
    void onlyOneConcurrentBookingCanReserveTheSameTime() throws Exception {
        Treatment treatment = treatmentRepository.saveAndFlush(
                new Treatment("Concurrency test", "Test treatment", BigDecimal.TEN, 30));
        ExecutorService executor = Executors.newFixedThreadPool(2);
        List<Booking> createdBookings = new CopyOnWriteArrayList<>();
        try {
            LocalDate date = null;
            LocalTime time = null;
            for (int i = 1; i < 30; i++) {
                LocalDate candidate = LocalDate.now().plusDays(i);
                List<LocalTime> times = availabilityService.getAvailableTimes(candidate, 30);
                if (!times.isEmpty()) {
                    date = candidate;
                    time = times.get(0);
                    break;
                }
            }
            assertNotNull(date, "Testdatabasen skal have en ledig tid inden for 30 dage");
            final LocalDate bookingDate = date;
            final LocalTime bookingTime = time;
            CountDownLatch ready = new CountDownLatch(2);
            CountDownLatch start = new CountDownLatch(1);
            List<Future<Object>> results = new ArrayList<>();
            for (int i = 0; i < 2; i++) {
                results.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Testen kunne ikke starte begge tråde");
                    }
                    try {
                        Booking booking = bookingService.createBooking(List.of(treatment.getId()), bookingDate,
                                bookingTime, new BookingRequest("Test Kunde", "12345678", "test@example.com"));
                        createdBookings.add(booking);
                        return booking;
                    } catch (IllegalArgumentException ex) {
                        return ex;
                    }
                }));
            }
            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS), "Begge tråde skal være klar");
            } finally {
                start.countDown();
            }
            List<Object> outcomes = new ArrayList<>();
            for (Future<Object> result : results) {
                Object outcome = result.get(30, TimeUnit.SECONDS);
                outcomes.add(outcome);
            }
            assertEquals(1, createdBookings.size(), "Præcis én booking skal lykkes");
            assertEquals(1, outcomes.stream().filter(IllegalArgumentException.class::isInstance)
                    .map(IllegalArgumentException.class::cast)
                    .filter(e -> e.getMessage().contains("ikke længere ledigt")).count());
            assertEquals(1, bookingRepository
                    .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                            bookingDate.atTime(bookingTime).plusMinutes(30),
                            bookingDate.atTime(bookingTime),
                            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)).size());
        } finally {
            assertTrue(stopExecutor(executor),
                    "Testens tråde kunne ikke stoppes; testdata kan kræve manuel oprydning");
            cleanup(createdBookings, treatment);
        }
    }
    @Test
    void cannotCreatePartiallyOverlappingBooking() {
        Treatment treatment = treatmentRepository.saveAndFlush(
                new Treatment("Overlap test", "Test treatment", BigDecimal.TEN, 60)
        );

        List<Booking> createdBookings = new ArrayList<>();

        try {
            LocalDate date = null;
            LocalTime time = null;

            // Find en dag med to ledige tider med 30 minutters mellemrum.
            for (int i = 1; i < 30; i++) {
                LocalDate candidate = LocalDate.now().plusDays(i);
                List<LocalTime> times =
                        availabilityService.getAvailableTimes(candidate, 60);

                for (LocalTime candidateTime : times) {
                    if (times.contains(candidateTime.plusMinutes(30))) {
                        date = candidate;
                        time = candidateTime;
                        break;
                    }
                }

                if (date != null) {
                    break;
                }
            }

            assertNotNull(date, "Testdatabasen skal have to ledige tider");

            BookingRequest request = new BookingRequest(
                    "Test Kunde", "12345678", "test@example.com"
            );

            Booking firstBooking = bookingService.createBooking(
                    List.of(treatment.getId()), date, time, request
            );
            createdBookings.add(firstBooking);

            LocalDate bookingDate = date;
            LocalTime overlappingTime = time.plusMinutes(30);

            IllegalArgumentException exception = assertThrows(
                    IllegalArgumentException.class,
                    () -> createdBookings.add(bookingService.createBooking(
                            List.of(treatment.getId()),
                            bookingDate,
                            overlappingTime,
                            request
                    ))
            );

        assertEquals(
                "Det valgte tidspunkt er ikke længere ledigt.",
                exception.getMessage()
        );

        assertEquals(1, bookingRepository
                .findByStartTimeLessThanAndEndTimeGreaterThanAndStatusIn(
                        bookingDate.atTime(overlappingTime).plusMinutes(60),
                        bookingDate.atTime(overlappingTime),
                        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)
                ).size());
    } finally {
        cleanup(createdBookings, treatment);
    }
}

    private void cleanup(List<Booking> bookings, Treatment treatment) {
        for (Booking booking : bookings) {
            Long customerId = booking.getCustomer().getId();
            bookingRepository.deleteById(booking.getId());
            customerRepository.deleteById(customerId);
        }
        treatmentRepository.deleteById(treatment.getId());
    }

    private boolean stopExecutor(ExecutorService executor) {
        executor.shutdown();
        boolean interrupted = false;
        try {
            try {
                if (executor.awaitTermination(35, TimeUnit.SECONDS)) return true;
            } catch (InterruptedException e) {
                interrupted = true;
            }
            executor.shutdownNow();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            while (!executor.isTerminated()) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) return false;
                try {
                    if (executor.awaitTermination(remaining, TimeUnit.NANOSECONDS)) return true;
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
            return true;
        } finally {
            if (interrupted) Thread.currentThread().interrupt();
        }
    }
}
