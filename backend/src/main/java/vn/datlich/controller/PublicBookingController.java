package vn.datlich.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.datlich.dto.BookingDtos.*;
import vn.datlich.service.BookingService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/public/shops/{slug}")
public class PublicBookingController {

    private final BookingService bookingService;

    public PublicBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public PublicShopResponse getShop(@PathVariable String slug) {
        return bookingService.getPublicShop(slug);
    }

    @GetMapping("/slots")
    public AvailableSlotsResponse getSlots(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return bookingService.getAvailableSlots(slug, serviceId, date);
    }

    @PostMapping("/bookings")
    public ResponseEntity<PublicBookingConfirmation> createBooking(
            @PathVariable String slug,
            @Valid @RequestBody CreatePublicBookingRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(bookingService.createPublicBooking(slug, request));
    }
}
