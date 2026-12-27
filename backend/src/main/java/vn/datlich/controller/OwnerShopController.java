package vn.datlich.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import vn.datlich.dto.ShopDtos.*;
import vn.datlich.service.ShopSettingsService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/owner/shop")
public class OwnerShopController {

    private final ShopSettingsService shopSettingsService;

    public OwnerShopController(ShopSettingsService shopSettingsService) {
        this.shopSettingsService = shopSettingsService;
    }

    @GetMapping
    public ShopSettingsResponse getShop() {
        return shopSettingsService.getShop();
    }

    @PutMapping
    public ShopSettingsResponse updateShop(@Valid @RequestBody UpdateShopRequest request) {
        return shopSettingsService.updateShop(request);
    }

    @GetMapping("/hours")
    public List<BusinessHourDto> getHours() {
        return shopSettingsService.getBusinessHours();
    }

    @PutMapping("/hours")
    public List<BusinessHourDto> updateHours(@Valid @RequestBody UpdateBusinessHoursRequest request) {
        return shopSettingsService.updateBusinessHours(request);
    }

    @GetMapping("/days-off")
    public List<DayOffResponse> listDaysOff() {
        return shopSettingsService.listDaysOff();
    }

    @PostMapping("/days-off")
    public ResponseEntity<DayOffResponse> addDayOff(@Valid @RequestBody DayOffRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(shopSettingsService.addDayOff(request));
    }

    @DeleteMapping("/days-off/{id}")
    public Map<String, Boolean> deleteDayOff(@PathVariable Long id) {
        shopSettingsService.deleteDayOff(id);
        return Map.of("ok", true);
    }
}
