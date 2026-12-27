package vn.datlich.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.datlich.dto.AuthDtos.AuthUserResponse;
import vn.datlich.dto.BookingDtos.OwnerBookingResponse;
import vn.datlich.dto.ServiceDtos.DeleteServiceResponse;
import vn.datlich.dto.ServiceDtos.ServiceRequest;
import vn.datlich.dto.ShopDtos.*;
import vn.datlich.entity.BookingStatus;
import vn.datlich.exception.ApiException;
import vn.datlich.service.AuthService;
import vn.datlich.service.BookingService;
import vn.datlich.service.ServiceCatalogService;
import vn.datlich.service.ShopSettingsService;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Controller
@RequestMapping("/dashboard")
public class WebOwnerController {

    private final AuthService authService;
    private final BookingService bookingService;
    private final ServiceCatalogService serviceCatalogService;
    private final ShopSettingsService shopSettingsService;

    public WebOwnerController(
            AuthService authService,
            BookingService bookingService,
            ServiceCatalogService serviceCatalogService,
            ShopSettingsService shopSettingsService
    ) {
        this.authService = authService;
        this.bookingService = bookingService;
        this.serviceCatalogService = serviceCatalogService;
        this.shopSettingsService = shopSettingsService;
    }

    private void attachOwner(Model model, String active) {
        AuthUserResponse user = authService.me();
        model.addAttribute("owner", user);
        model.addAttribute("activeNav", active);
    }

    @GetMapping
    public String dashboard(Model model) {
        attachOwner(model, "home");
        model.addAttribute("summary", bookingService.getDashboardSummary());
        return "dashboard/index";
    }

    @GetMapping("/bookings")
    public String bookings(
            @RequestParam(required = false, defaultValue = "week") String view,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate anchor,
            @RequestParam(required = false) String status,
            Model model
    ) {
        attachOwner(model, "bookings");
        ShopSettingsResponse shop = shopSettingsService.getShop();
        LocalDate today = LocalDate.now(ZoneId.of(shop.timezone()));
        LocalDate chosenAnchor = anchor != null ? anchor : today;

        boolean dayMode = "day".equals(view);
        LocalDate from = dayMode ? chosenAnchor : chosenAnchor.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate to = dayMode ? chosenAnchor : from.plusDays(6);

        BookingStatus statusEnum = null;
        if (status != null && !status.isBlank() && !"ALL".equals(status)) {
            try {
                statusEnum = BookingStatus.valueOf(status);
            } catch (IllegalArgumentException ignored) {}
        }

        List<OwnerBookingResponse> list = bookingService.listOwnerBookings(from, to, statusEnum);
        Map<LocalDate, List<OwnerBookingResponse>> grouped = new LinkedHashMap<>();
        for (OwnerBookingResponse b : list) {
            grouped.computeIfAbsent(b.date(), k -> new ArrayList<>()).add(b);
        }

        model.addAttribute("viewMode", dayMode ? "day" : "week");
        model.addAttribute("anchorDate", chosenAnchor);
        model.addAttribute("prevDate", dayMode ? chosenAnchor.minusDays(1) : chosenAnchor.minusDays(7));
        model.addAttribute("nextDate", dayMode ? chosenAnchor.plusDays(1) : chosenAnchor.plusDays(7));
        model.addAttribute("today", today);
        model.addAttribute("rangeFrom", from);
        model.addAttribute("rangeTo", to);
        model.addAttribute("statusFilter", statusEnum == null ? "ALL" : statusEnum.name());
        model.addAttribute("groupedBookings", grouped);
        return "dashboard/bookings";
    }

    @PostMapping("/bookings/{id}/status")
    public String updateBookingStatus(
            @PathVariable Long id,
            @RequestParam BookingStatus status,
            @RequestParam(required = false, defaultValue = "/dashboard/bookings") String redirectTo,
            RedirectAttributes ra
    ) {
        try {
            bookingService.updateBookingStatus(id, status);
            ra.addFlashAttribute("notice", "Đã cập nhật trạng thái lịch hẹn.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        if (!redirectTo.startsWith("/dashboard")) {
            redirectTo = "/dashboard/bookings";
        }
        return "redirect:" + redirectTo;
    }

    @GetMapping("/services")
    public String services(
            @RequestParam(required = false) Long editId,
            Model model
    ) {
        attachOwner(model, "services");
        var list = serviceCatalogService.listOwnerServices();
        model.addAttribute("services", list);
        if (editId != null) {
            list.stream().filter(s -> s.id().equals(editId)).findFirst()
                .ifPresent(s -> model.addAttribute("editing", s));
        }
        return "dashboard/services";
    }

    @PostMapping("/services")
    public String createService(
            @RequestParam String name,
            @RequestParam(required = false, defaultValue = "") String description,
            @RequestParam Long priceVnd,
            @RequestParam Integer durationMinutes,
            @RequestParam(required = false, defaultValue = "false") boolean active,
            RedirectAttributes ra
    ) {
        try {
            serviceCatalogService.create(new ServiceRequest(name, description, priceVnd, durationMinutes, active));
            ra.addFlashAttribute("notice", "Đã thêm dịch vụ mới.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/services";
    }

    @PostMapping("/services/{id}")
    public String updateService(
            @PathVariable Long id,
            @RequestParam String name,
            @RequestParam(required = false, defaultValue = "") String description,
            @RequestParam Long priceVnd,
            @RequestParam Integer durationMinutes,
            @RequestParam(required = false, defaultValue = "false") boolean active,
            RedirectAttributes ra
    ) {
        try {
            serviceCatalogService.update(id, new ServiceRequest(name, description, priceVnd, durationMinutes, active));
            ra.addFlashAttribute("notice", "Đã cập nhật dịch vụ.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/services";
    }

    @PostMapping("/services/{id}/delete")
    public String deleteService(@PathVariable Long id, RedirectAttributes ra) {
        try {
            DeleteServiceResponse res = serviceCatalogService.delete(id);
            ra.addFlashAttribute("notice", res.message());
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/services";
    }

    @GetMapping("/settings")
    public String settings(Model model) {
        attachOwner(model, "settings");
        ShopSettingsResponse shop = shopSettingsService.getShop();
        model.addAttribute("shop", shop);
        model.addAttribute("hours", shopSettingsService.getBusinessHours());
        model.addAttribute("daysOff", shopSettingsService.listDaysOff());
        model.addAttribute("today", LocalDate.now(ZoneId.of(shop.timezone())));
        return "dashboard/settings";
    }

    @PostMapping("/settings/shop")
    public String updateShop(
            @RequestParam String name,
            @RequestParam String slug,
            @RequestParam(required = false, defaultValue = "") String description,
            @RequestParam(required = false, defaultValue = "") String phone,
            @RequestParam(required = false, defaultValue = "") String address,
            @RequestParam Integer slotStepMin,
            @RequestParam(required = false, defaultValue = "false") boolean active,
            RedirectAttributes ra
    ) {
        try {
            shopSettingsService.updateShop(new UpdateShopRequest(name, slug, description, phone, address, slotStepMin, active));
            ra.addFlashAttribute("notice", "Đã lưu thông tin cửa hàng.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/settings";
    }

    @PostMapping("/settings/hours")
    public String updateHours(
            @RequestParam Map<String, String> params,
            RedirectAttributes ra
    ) {
        try {
            List<BusinessHourDto> hours = new ArrayList<>();
            for (short day = 1; day <= 7; day++) {
                boolean closed = params.containsKey("closed_" + day);
                LocalTime open = closed ? null : parseTimeOrDefault(params.get("open_" + day), LocalTime.of(9, 0));
                LocalTime close = closed ? null : parseTimeOrDefault(params.get("close_" + day), LocalTime.of(20, 0));
                hours.add(new BusinessHourDto(day, closed, open, close));
            }
            shopSettingsService.updateBusinessHours(new UpdateBusinessHoursRequest(hours));
            ra.addFlashAttribute("notice", "Đã lưu giờ mở cửa.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/settings";
    }

    @PostMapping("/settings/days-off")
    public String addDayOff(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate offDate,
            @RequestParam(required = false, defaultValue = "") String reason,
            RedirectAttributes ra
    ) {
        try {
            shopSettingsService.addDayOff(new DayOffRequest(offDate, reason));
            ra.addFlashAttribute("notice", "Đã thêm ngày nghỉ.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/settings";
    }

    @PostMapping("/settings/days-off/{id}/delete")
    public String deleteDayOff(@PathVariable Long id, RedirectAttributes ra) {
        try {
            shopSettingsService.deleteDayOff(id);
            ra.addFlashAttribute("notice", "Đã xóa ngày nghỉ.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/dashboard/settings";
    }

    private LocalTime parseTimeOrDefault(String raw, LocalTime fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        return LocalTime.parse(raw.trim());
    }
}
