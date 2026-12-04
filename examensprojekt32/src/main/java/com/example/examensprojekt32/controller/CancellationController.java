package com.example.examensprojekt32.controller;

import com.example.examensprojekt32.model.Booking;
import com.example.examensprojekt32.service.CancellationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/booking/cancel")
public class CancellationController {

    private final CancellationService cancellationService;

    public CancellationController(
            CancellationService cancellationService) {
        this.cancellationService = cancellationService;
    }

    // US09 - Vis booking og aflysningsmulighed
    @GetMapping
    public String showCancellation(
            @RequestParam String token,
            Model model) {

        try {
            Booking booking =
                    cancellationService.getBooking(token);

            model.addAttribute("booking", booking);
            model.addAttribute("token", token);
            model.addAttribute("canCancel",
                    cancellationService.canCancel(booking));

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
        }

        return "cancel-booking";
    }

    // US09 - Bekræft aflysning
    @PostMapping
    public String cancelBooking(
            @RequestParam String token,
            Model model) {

        try {
            Booking booking =
                    cancellationService.cancelBooking(token);

            model.addAttribute("booking", booking);

            return "cancellation-confirmation";

        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());

            return "cancel-booking";
        }
    }
}