package vn.datlich.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import vn.datlich.exception.ApiException;
import vn.datlich.service.BookingService;

@Controller
@RequestMapping("/my-bookings")
public class CustomerBookingController {

    private final BookingService bookingService;

    public CustomerBookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @GetMapping
    public String lookupForm() {
        return "booking/lookup";
    }

    @PostMapping
    public String lookup(@RequestParam String phone, Model model) {
        model.addAttribute("phone", phone);
        try {
            model.addAttribute("bookings", bookingService.findCustomerBookingsByPhone(phone));
        } catch (ApiException ex) {
            model.addAttribute("error", ex.getMessage());
        }
        return "booking/lookup";
    }
}
