package com.example.examensprojekt32;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.model.Customer;
import com.example.examensprojekt32.model.Treatment;
import com.example.examensprojekt32.repository.BookingRepository;
import com.example.examensprojekt32.repository.CustomerRepository;
import com.example.examensprojekt32.repository.TreatmentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingRepositoryIntegrationTest {

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private TreatmentRepository treatmentRepository;

    @Test
    void returnsUpcomingBookingsSortedWithCustomerAndTreatments() {
        Customer customer = customerRepository.save(
                new Customer("Mads Jensen", "12345678", "mads@example.com"));
        Treatment hijama = treatmentRepository.save(
                new Treatment("Hijama", "Beskrivelse", new BigDecimal("399.00"), 30));

        LocalDateTime base = LocalDateTime.of(2030, 1, 10, 0, 0);

        bookingRepository.save(new Booking(
                base.withHour(14), base.withHour(14).plusMinutes(30),
                BookingStatus.CONFIRMED, customer, List.of(hijama)));
        bookingRepository.save(new Booking(
                base.withHour(10), base.withHour(10).plusMinutes(30),
                BookingStatus.PENDING, customer, List.of(hijama)));
        bookingRepository.save(new Booking(
                base.minusDays(1).withHour(10), base.minusDays(1).withHour(11),
                BookingStatus.CONFIRMED, customer, List.of(hijama)));

        List<Booking> result =
                bookingRepository.findByStartTimeGreaterThanEqualOrderByStartTimeAsc(base);

        assertEquals(2, result.size());
        assertEquals(10, result.get(0).getStartTime().getHour());
        assertEquals(14, result.get(1).getStartTime().getHour());
        assertEquals("Mads Jensen", result.get(0).getCustomer().getName());
        assertEquals("Hijama", result.get(0).getTreatments().get(0).getName());
    }
}