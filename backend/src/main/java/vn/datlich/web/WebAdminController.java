package vn.datlich.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.datlich.controller.AdminController;
import vn.datlich.exception.ApiException;
import vn.datlich.service.AuthService;

import java.util.Locale;

@Controller
@RequestMapping("/admin")
public class WebAdminController {

    private final AdminController adminController;
    private final AuthService authService;

    public WebAdminController(AdminController adminController, AuthService authService) {
        this.adminController = adminController;
        this.authService = authService;
    }

    @GetMapping
    public String index(@RequestParam(required = false, defaultValue = "") String q, Model model) {
        AdminController.AdminShopsOverview overview = adminController.listShops();
        String query = q.trim().toLowerCase(Locale.ROOT);
        var shops = query.isEmpty()
            ? overview.shops()
            : overview.shops().stream()
                .filter(s -> s.name().toLowerCase(Locale.ROOT).contains(query)
                    || s.slug().toLowerCase(Locale.ROOT).contains(query)
                    || s.ownerEmail().toLowerCase(Locale.ROOT).contains(query)
                    || s.ownerName().toLowerCase(Locale.ROOT).contains(query))
                .toList();

        model.addAttribute("admin", authService.me());
        model.addAttribute("overview", overview);
        model.addAttribute("shops", shops);
        model.addAttribute("q", q);
        return "admin/index";
    }

    @PostMapping("/shops/{id}/status")
    public String toggleShop(
            @PathVariable Long id,
            @RequestParam boolean active,
            RedirectAttributes ra
    ) {
        try {
            adminController.updateShopStatus(id, new AdminController.UpdateShopActiveRequest(active));
            ra.addFlashAttribute("notice", active ? "Đã mở lại cửa hàng." : "Đã tạm khóa cửa hàng.");
        } catch (ApiException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin";
    }
}
