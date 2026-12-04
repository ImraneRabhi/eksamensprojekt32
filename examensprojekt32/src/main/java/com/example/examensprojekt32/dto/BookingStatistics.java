package com.example.examensprojekt32.dto;

import java.time.LocalDate;

// Resultatet af statistikken for en periode.
// from og to sendes med, så siden kan vise hvilken periode tallene gælder for.
public record BookingStatistics(LocalDate from, LocalDate to, long completed, long noShow) {
}