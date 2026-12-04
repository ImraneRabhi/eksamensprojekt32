package com.example.examensprojekt32.controller;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.service.CancellationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/booking/cancel")
public class CancellationController {

    private final CancellationService cancellationService;

    public CancellationController(
            CancellationService cancellationService) {
        this.cancellationService = cancellationService;
    }

    // US09 - Vis aflysningsformular
    @GetMapping
    public String showCancellation() {

        return "cancel-booking";
    }

    // US09 - Find kundens bookinger
    @PostMapping("/find")
    public String findBookings(
            @RequestParam String phoneNumber,
            Model model) {

        try {

            List<Booking> bookings =
                    cancellationService.findBookings(phoneNumber);

            List<Long> cancellableBookingIds = bookings.stream()
                    .filter(cancellationService::canCancel)
                    .map(Booking::getId)
                    .toList();

            model.addAttribute("bookings", bookings);
            model.addAttribute("phoneNumber", phoneNumber);
            model.addAttribute(
                    "cancellableBookingIds",
                    cancellableBookingIds
            );

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());
        }

        return "cancel-booking";
    }

    // US09 - Aflys den valgte booking
    @PostMapping
    public String cancelBooking(
            @RequestParam Long bookingId,
            @RequestParam String phoneNumber,
            Model model) {

        try {

            Booking booking = cancellationService.cancelBooking(
                    bookingId,
                    phoneNumber
            );

            model.addAttribute("booking", booking);

            return "cancellation-confirmation";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "cancel-booking";
        }
    }
}