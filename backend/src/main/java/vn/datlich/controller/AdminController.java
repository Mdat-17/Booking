package vn.datlich.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import vn.datlich.entity.Shop;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.BookingRepository;
import vn.datlich.repository.ServiceRepository;
import vn.datlich.repository.ShopRepository;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ShopRepository shopRepository;
    private final ServiceRepository serviceRepository;
    private final BookingRepository bookingRepository;

    public AdminController(
            ShopRepository shopRepository,
            ServiceRepository serviceRepository,
            BookingRepository bookingRepository
    ) {
        this.shopRepository = shopRepository;
        this.serviceRepository = serviceRepository;
        this.bookingRepository = bookingRepository;
    }

    public record AdminShopItem(
        Long id,
        String name,
        String slug,
        String ownerName,
        String ownerEmail,
        String phone,
        String address,
        boolean active,
        long totalServices,
        long totalBookings,
        Instant createdAt
    ) {}

    public record AdminShopsOverview(
        long totalShops,
        long activeShops,
        long inactiveShops,
        long totalServices,
        long totalBookings,
        List<AdminShopItem> shops
    ) {}

    public record UpdateShopActiveRequest(@NotNull Boolean active) {}

    @GetMapping("/shops")
    @Transactional(readOnly = true)
    public AdminShopsOverview listShops() {
        List<Shop> shops = shopRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));

        long activeShops = 0;
        long totalServices = 0;
        long totalBookings = 0;

        List<AdminShopItem> items = shops.stream().map(s -> new AdminShopItem(
            s.getId(),
            s.getName(),
            s.getSlug(),
            s.getOwner().getFullName(),
            s.getOwner().getEmail(),
            s.getPhone(),
            s.getAddress(),
            s.isActive(),
            serviceRepository.countByShopId(s.getId()),
            bookingRepository.countByShopId(s.getId()),
            s.getCreatedAt()
        )).toList();

        for (AdminShopItem item : items) {
            if (item.active()) activeShops++;
            totalServices += item.totalServices();
            totalBookings += item.totalBookings();
        }

        return new AdminShopsOverview(
            items.size(),
            activeShops,
            items.size() - activeShops,
            totalServices,
            totalBookings,
            items
        );
    }

    @PatchMapping("/shops/{id}/status")
    @Transactional
    public AdminShopItem updateShopStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateShopActiveRequest req
    ) {
        Shop shop = shopRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng."));
        shop.setActive(req.active());
        shop = shopRepository.save(shop);
        return new AdminShopItem(
            shop.getId(),
            shop.getName(),
            shop.getSlug(),
            shop.getOwner().getFullName(),
            shop.getOwner().getEmail(),
            shop.getPhone(),
            shop.getAddress(),
            shop.isActive(),
            serviceRepository.countByShopId(shop.getId()),
            bookingRepository.countByShopId(shop.getId()),
            shop.getCreatedAt()
        );
    }
}
