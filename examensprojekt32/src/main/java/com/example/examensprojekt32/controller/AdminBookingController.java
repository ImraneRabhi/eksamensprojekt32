package com.example.examensprojekt32.controller;

import com.example.examensprojekt32.service.BookingOverviewService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/bookings")
public class AdminBookingController {

    private final BookingOverviewService bookingOverviewService;

    public AdminBookingController(BookingOverviewService bookingOverviewService) {
        this.bookingOverviewService = bookingOverviewService;
    }

    @GetMapping
    public String showBookings(Model model) {
        model.addAttribute("bookings", bookingOverviewService.getUpcomingBookings());
        return "admin-bookings";
    }
}