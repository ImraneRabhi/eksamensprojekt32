package com.example.examensprojekt32.controller;

import com.example.examensprojekt32.dto.BookingRequest;
import com.example.examensprojekt32.dto.CalendarDay;
import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.service.AvailabilityService;
import com.example.examensprojekt32.service.BookingService;
import jakarta.servlet.http.HttpSession;
import com.example.examensprojekt32.model.PaymentMethod;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/booking")
public class BookingController {

    private static final int DAYS_AHEAD = 30;

    private final BookingService bookingService;
    private final AvailabilityService availabilityService;

    public BookingController(BookingService bookingService,
                             AvailabilityService availabilityService) {
        this.bookingService = bookingService;
        this.availabilityService = availabilityService;
    }

    // US02 - Vis behandlinger

    @GetMapping
    public String showBooking(Model model) {

        model.addAttribute("treatments",
                bookingService.getAllTreatments());

        return "booking";
    }

    // US02 - Vælg behandlinger

    @PostMapping
    public String selectTreatments(
            @RequestParam(name = "treatmentIds", required = false)
            List<Long> treatmentIds,
            Model model,
            HttpSession session) {

        model.addAttribute("treatments",
                bookingService.getAllTreatments());

        session.removeAttribute("selectedTreatmentIds");

        try {
            model.addAttribute("selectedTreatments",
                    bookingService.getSelectedTreatments(treatmentIds));

            model.addAttribute("totalPrice",
                    bookingService.calculateTotalPrice(treatmentIds));

            model.addAttribute("totalDuration",
                    bookingService.calculateDuration(treatmentIds));

            session.setAttribute("selectedTreatmentIds",
                    List.copyOf(treatmentIds));

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "home";
    }

    // US03 og US06 - Vis ledige og bookede tidspunkter

    @GetMapping("/times")
    public String showAvailableTimes(
            @RequestParam(name = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,
            HttpSession session,
            Model model) {

        @SuppressWarnings("unchecked")
        List<Long> treatmentIds =
                (List<Long>) session.getAttribute("selectedTreatmentIds");

        if (treatmentIds == null || treatmentIds.isEmpty()) {
            return "redirect:/booking";
        }

        LocalDate today = LocalDate.now();

        if (date != null && (date.isBefore(today)
                || !date.isBefore(today.plusDays(DAYS_AHEAD)))) {

            return "redirect:/booking/times";
        }

        int duration = bookingService.calculateDuration(treatmentIds);

        List<LocalDate> availableDates =
                availabilityService.getAvailableDates(DAYS_AHEAD, duration);

        model.addAttribute("totalDuration", duration);
        model.addAttribute("availableDates", availableDates);

        model.addAttribute("calendarWeeks",
                buildCalendarWeeks(availableDates, date));

        if (date != null) {

            model.addAttribute("selectedDate", date);

            try {
                List<LocalTime> allTimes =
                        availabilityService.getAllTimes(date, duration);

                List<LocalTime> availableTimes =
                        availabilityService.getAvailableTimes(date, duration);

                model.addAttribute("allTimes", allTimes);
                model.addAttribute("availableTimes", availableTimes);

            } catch (IllegalArgumentException e) {
                model.addAttribute("error", e.getMessage());
            }
        }

        return "times";
    }

    // US06 - Vis formular til kontaktoplysninger

    @GetMapping("/details")
    public String showBookingDetails(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime time,

            HttpSession session,
            Model model) {

        @SuppressWarnings("unchecked")
        List<Long> treatmentIds =
                (List<Long>) session.getAttribute("selectedTreatmentIds");

        if (treatmentIds == null || treatmentIds.isEmpty()) {
            return "redirect:/booking";
        }

        LocalDate today = LocalDate.now();

        if (date.isBefore(today) ||
                !date.isBefore(today.plusDays(DAYS_AHEAD))) {

            return "redirect:/booking/times";
        }

        int duration = bookingService.calculateDuration(treatmentIds);

        if (!availabilityService.getAvailableTimes(date, duration)
                .contains(time)) {

            return "redirect:/booking/times";
        }

        // Valget sendes med i formularen og gemmes ikke i sessionen.
        // Så bliver præcis det, kunden ser, booket - også ved flere faner.
        addBookingDetails(model, treatmentIds, date, time);

        return "booking-details";
    }

    // US06 - Bekræft og gem booking

    @PostMapping("/confirm")
    public String confirmBooking(
            @RequestParam(name = "treatmentIds", required = false)
            List<Long> treatmentIds,

            @RequestParam(name = "date", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(name = "time", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.TIME)
            LocalTime time,

            @RequestParam String name,
            @RequestParam String phoneNumber,
            @RequestParam String email,

            @RequestParam(name = "paymentMethod", required = false)
            PaymentMethod paymentMethod,

            HttpSession session,
            Model model) {

        // Værdierne kommer fra formularen, som kunden har set.
        // createPaidBooking validerer behandlinger, dato og ledighed og betaler gebyret.

        if (treatmentIds == null || treatmentIds.isEmpty()
                || date == null || time == null) {

            return "redirect:/booking";
        }

        try {
            BookingRequest request =
                    new BookingRequest(name, phoneNumber, email);

            Booking booking = bookingService.createPaidBooking(
                    treatmentIds, date, time, request, paymentMethod);

            model.addAttribute("booking", booking);

            session.removeAttribute("selectedTreatmentIds");

            return "booking-confirmation";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            try {
                addBookingDetails(model, treatmentIds, date, time);
            } catch (IllegalArgumentException invalidSelection) {
                return "redirect:/booking";
            }

            model.addAttribute("name", name);
            model.addAttribute("phoneNumber", phoneNumber);
            model.addAttribute("email", email);
            model.addAttribute("selectedPaymentMethod", paymentMethod);

            return "booking-details";
        }

    }

    // US06 - Tilføj bookingoplysninger til modellen

    private void addBookingDetails(
            Model model,
            List<Long> treatmentIds,
            LocalDate date,
            LocalTime time) {

        model.addAttribute("selectedDate", date);
        model.addAttribute("selectedTime", time);

        model.addAttribute("selectedTreatments",
                bookingService.getSelectedTreatments(treatmentIds));

        model.addAttribute("totalPrice",
                bookingService.calculateTotalPrice(treatmentIds));

        model.addAttribute("totalDuration",
                bookingService.calculateDuration(treatmentIds));

        model.addAttribute("totalDuration",
                bookingService.calculateDuration(treatmentIds));

        model.addAttribute("bookingFee",
                bookingService.getBookingFee());


        model.addAttribute("paymentMethods",
                PaymentMethod.values());
    }



    // US03 - Opbyg kalenderens uger

    private List<List<CalendarDay>> buildCalendarWeeks(
            List<LocalDate> availableDates,
            LocalDate selectedDate) {

        Set<LocalDate> available = new HashSet<>(availableDates);

        LocalDate today = LocalDate.now();
        LocalDate lastDay = today.plusDays(DAYS_AHEAD - 1);

        LocalDate start = today.with(
                TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        LocalDate end = lastDay.with(
                TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        List<List<CalendarDay>> weeks = new ArrayList<>();
        List<CalendarDay> week = new ArrayList<>();

        for (LocalDate day = start;
             !day.isAfter(end);
             day = day.plusDays(1)) {

            week.add(new CalendarDay(
                    day,
                    available.contains(day),
                    day.equals(selectedDate)));

            if (week.size() == 7) {
                weeks.add(week);
                week = new ArrayList<>();
            }
        }

        return weeks;
    }
}