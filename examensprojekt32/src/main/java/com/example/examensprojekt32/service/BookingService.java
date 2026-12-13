package com.example.examensprojekt32.service;

import com.example.examensprojekt32.dto.BookingRequest;
import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.model.BookingStatus;
import com.example.examensprojekt32.model.Customer;
import com.example.examensprojekt32.model.Treatment;
import com.example.examensprojekt32.repository.BookingRepository;
import com.example.examensprojekt32.repository.CustomerRepository;
import com.example.examensprojekt32.repository.TreatmentRepository;
import com.example.examensprojekt32.repository.WorkingDayRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.examensprojekt32.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BookingService {
    // US10 - Bookinggebyr ændres kun her.
    public static final BigDecimal BOOKING_FEE = new BigDecimal("100.00");

    private final TreatmentProvider treatmentProvider;
    private final TreatmentRepository treatmentRepository;
    private final CustomerRepository customerRepository;
    private final BookingRepository bookingRepository;
    private final AvailabilityService availabilityService;
    private final WorkingDayRepository workingDayRepository;

    public BookingService(
            TreatmentProvider treatmentProvider,
            TreatmentRepository treatmentRepository,
            CustomerRepository customerRepository,
            BookingRepository bookingRepository,
            AvailabilityService availabilityService,
            WorkingDayRepository workingDayRepository) {

        this.treatmentProvider = treatmentProvider;
        this.treatmentRepository = treatmentRepository;
        this.customerRepository = customerRepository;
        this.bookingRepository = bookingRepository;
        this.availabilityService = availabilityService;
        this.workingDayRepository = workingDayRepository;
    }

    // US02 - Hent alle behandlinger

    public List<TreatmentData> getAllTreatments() {
        return List.copyOf(treatmentProvider.getAllTreatments());
    }

    // US02 - Hent valgte behandlinger

    public List<TreatmentData> getSelectedTreatments(List<Long> ids) {

        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException(
                    "Du skal vælge mindst én behandling.");
        }

        List<TreatmentData> treatments =
                List.copyOf(treatmentProvider.getSelectedTreatments(ids));

        if (treatments.size() != ids.size()) {
            throw new IllegalArgumentException(
                    "Ugyldigt behandlingsvalg.");
        }

        return treatments;
    }

    // US02 - Beregn samlet pris

    public BigDecimal calculateTotalPrice(List<Long> ids) {
        return getSelectedTreatments(ids).stream()
                .map(TreatmentData::getPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // US02 - Beregn samlet varighed

    public int calculateDuration(List<Long> ids) {
        return getSelectedTreatments(ids).stream()
                .mapToInt(TreatmentData::getDurationMinutes)
                .sum();
    }

    // US10 - Hent bookinggebyret

    public BigDecimal getBookingFee() {
        return BOOKING_FEE;
    }

    // US06 - Opret og gem booking

    @Transactional
    public Booking createBooking(
            List<Long> treatmentIds,
            LocalDate date,
            LocalTime time,
            BookingRequest request) {

        validateCustomer(request);

        if (date == null || time == null) {
            throw new IllegalArgumentException(
                    "Du skal vælge en dato og et tidspunkt.");
        }

        LocalDate today = LocalDate.now();

        if (date.isBefore(today) ||
                !date.isBefore(today.plusDays(30))) {

            throw new IllegalArgumentException(
                    "Datoen er uden for bookingperioden.");
        }

        // Lås arbejdsdagen før opslag i databasen
        // for at forhindre samtidige dobbeltbookinger

        workingDayRepository
                .findByDayOfWeekForUpdate(date.getDayOfWeek())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Arbejdsdagen findes ikke."));

        int duration = calculateDuration(treatmentIds);

        List<Treatment> treatments =
                treatmentRepository.findAllById(treatmentIds);

        if (treatments.size() != treatmentIds.size()) {
            throw new IllegalArgumentException(
                    "Ugyldigt behandlingsvalg.");
        }

        // Kontrollér, at tidspunktet stadig er ledigt

        if (!availabilityService
                .getAvailableTimes(date, duration)
                .contains(time)) {

            throw new IllegalArgumentException(
                    "Det valgte tidspunkt er ikke længere ledigt.");
        }

        // Beregn starttid og sluttid

        LocalDateTime startTime = date.atTime(time);
        LocalDateTime endTime = startTime.plusMinutes(duration);

        // Opret og gem kunden

        Customer customer = new Customer(
                request.name().trim(),
                request.phoneNumber().trim(),
                request.email().trim()
        );

        Customer savedCustomer =
                customerRepository.save(customer);

        // Opret bookingen

        Booking booking = new Booking(
                startTime,
                endTime,
                BookingStatus.PENDING,
                savedCustomer,
                treatments
        );

        // Gem bookingen.
        // Databaselåsen frigives, når transaktionen afsluttes.

        return bookingRepository.save(booking);
    }
    // US10 - Opret booking og betal bookinggebyret

    @Transactional
    public Booking createPaidBooking(
            List<Long> treatmentIds,
            LocalDate date,
            LocalTime time,
            BookingRequest request,
            PaymentMethod paymentMethod) {

        if (paymentMethod == null) {
            throw new IllegalArgumentException(
                    "Du skal vælge en betalingsmetode.");
        }

        Booking booking = createBooking(treatmentIds, date, time, request);

        booking.markAsPaid(BOOKING_FEE, paymentMethod, LocalDateTime.now());

        return bookingRepository.save(booking);
    }

    // US06 - Validér kundens kontaktoplysninger

    private void validateCustomer(BookingRequest request) {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Kontaktoplysninger mangler.");
        }

        if (request.name() == null ||
                request.name().isBlank()) {

            throw new IllegalArgumentException(
                    "Du skal indtaste dit navn.");
        }

        if (request.phoneNumber() == null ||
                !request.phoneNumber().trim()
                        .matches("(\\+45\\s?)?[0-9]{8}")) {

            throw new IllegalArgumentException(
                    "Du skal indtaste et gyldigt telefonnummer.");
        }

        if (request.email() == null ||
                !request.email().trim()
                        .matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {

            throw new IllegalArgumentException(
                    "Du skal indtaste en gyldig e-mail.");
        }
    }
}