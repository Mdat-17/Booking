package vn.datlich.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import vn.datlich.dto.BookingDtos.*;
import vn.datlich.entity.BookingStatus;
import vn.datlich.service.BookingService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/owner")
public class OwnerBookingController {

    private final BookingService bookingService;

    public OwnerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping("/bookings")
    public List<OwnerBookingResponse> listBookings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) BookingStatus status
    ) {
        return bookingService.listOwnerBookings(from, to, status);
    }

    @PatchMapping("/bookings/{id}/status")
    public OwnerBookingResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBookingStatusRequest request
    ) {
        return bookingService.updateBookingStatus(id, request.status());
    }

    @GetMapping("/dashboard")
    public DashboardSummaryResponse dashboard() {
        return bookingService.getDashboardSummary();
    }
}
