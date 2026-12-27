package vn.datlich.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.datlich.dto.BookingDtos.*;
import vn.datlich.exception.ApiException;
import vn.datlich.service.BookingService;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

@Controller
@RequestMapping("/booking/{slug}")
public class WebPublicController {

    private final BookingService bookingService;

    public WebPublicController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public String publicBookingPage(
            @PathVariable String slug,
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model
    ) {
        try {
            PublicShopResponse shop = bookingService.getPublicShop(slug);
            LocalDate today = LocalDate.now(ZoneId.of(shop.timezone()));
            LocalDate chosenDate = date != null ? date : today;
            Long chosenServiceId = serviceId;
            if (chosenServiceId == null && !shop.services().isEmpty()) {
                chosenServiceId = shop.services().getFirst().id();
            }

            AvailableSlotsResponse slots = null;
            if (chosenServiceId != null) {
                try {
                    slots = bookingService.getAvailableSlots(slug, chosenServiceId, chosenDate);
                } catch (ApiException ignored) {
                    // Service may have been deactivated
                }
            }

            model.addAttribute("shop", shop);
            model.addAttribute("today", today);
            model.addAttribute("maxDate", today.plusDays(90));
            model.addAttribute("selectedDate", chosenDate);
            model.addAttribute("selectedServiceId", chosenServiceId);
            model.addAttribute("slotsData", slots);
            return "booking/index";
        } catch (ApiException ex) {
            model.addAttribute("shopError", ex.getMessage());
            return "booking/index";
        }
    }

    @PostMapping
    public String submitBooking(
            @PathVariable String slug,
            @RequestParam Long serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String startTime,
            @RequestParam String customerName,
            @RequestParam String customerPhone,
            @RequestParam(required = false, defaultValue = "") String note,
            RedirectAttributes ra
    ) {
        if (startTime == null || startTime.isBlank()) {
            ra.addFlashAttribute("error", "Vui lòng chọn khung giờ trước khi đặt lịch.");
            return "redirect:/booking/" + slug + "?serviceId=" + serviceId + "&date=" + date;
        }
        try {
            PublicBookingConfirmation confirmation = bookingService.createPublicBooking(
                slug,
                new CreatePublicBookingRequest(
                    serviceId,
                    date,
                    LocalTime.parse(startTime.trim()),
                    customerName,
                    customerPhone,
                    note
                )
            );
            ra.addFlashAttribute("booking", confirmation);
            return "redirect:/booking/" + slug + "/success?code=" + confirmation.bookingCode();
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
            return "redirect:/booking/" + slug + "?serviceId=" + serviceId + "&date=" + date;
        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("error", "Khung giờ này vừa được đặt bởi khách khác. Vui lòng chọn giờ khác.");
            return "redirect:/booking/" + slug + "?serviceId=" + serviceId + "&date=" + date;
        }
    }

    @GetMapping("/success")
    public String successPage(
            @PathVariable String slug,
            @RequestParam(required = false, defaultValue = "") String code,
            Model model
    ) {
        model.addAttribute("slug", slug);
        model.addAttribute("code", code);
        return "booking/success";
    }
}
