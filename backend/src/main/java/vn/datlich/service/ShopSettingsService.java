package vn.datlich.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datlich.dto.ShopDtos.*;
import vn.datlich.entity.BusinessHour;
import vn.datlich.entity.Shop;
import vn.datlich.entity.ShopDayOff;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.BusinessHourRepository;
import vn.datlich.repository.ShopDayOffRepository;
import vn.datlich.repository.ShopRepository;
import vn.datlich.security.CurrentOwnerService;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class ShopSettingsService {

    private static final Set<Integer> ALLOWED_STEPS = Set.of(15, 30, 60);

    private final ShopRepository shopRepository;
    private final BusinessHourRepository businessHourRepository;
    private final ShopDayOffRepository shopDayOffRepository;
    private final CurrentOwnerService currentOwnerService;

    public ShopSettingsService(
            ShopRepository shopRepository,
            BusinessHourRepository businessHourRepository,
            ShopDayOffRepository shopDayOffRepository,
            CurrentOwnerService currentOwnerService
    ) {
        this.shopRepository = shopRepository;
        this.businessHourRepository = businessHourRepository;
        this.shopDayOffRepository = shopDayOffRepository;
        this.currentOwnerService = currentOwnerService;
    }

    @Transactional(readOnly = true)
    public ShopSettingsResponse getShop() {
        return toResponse(currentOwnerService.requireShop());
    }

    @Transactional
    public ShopSettingsResponse updateShop(UpdateShopRequest req) {
        Shop shop = currentOwnerService.requireShop();
        if (!ALLOWED_STEPS.contains(req.slotStepMin())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_STEP", "Khoảng cách khung giờ chỉ hỗ trợ 15, 30 hoặc 60 phút.");
        }
        String newSlug = req.slug().trim().toLowerCase(Locale.ROOT);
        if (shopRepository.existsBySlugAndIdNot(newSlug, shop.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "SLUG_EXISTS", "Đường dẫn cửa hàng đã được sử dụng.");
        }
        shop.setName(req.name().trim());
        shop.setSlug(newSlug);
        shop.setDescription(trimToNull(req.description()));
        shop.setPhone(trimToNull(req.phone()));
        shop.setAddress(trimToNull(req.address()));
        shop.setSlotStepMin(req.slotStepMin());
        if (req.active() != null) {
            shop.setActive(req.active());
        }
        return toResponse(shopRepository.save(shop));
    }

    @Transactional(readOnly = true)
    public List<BusinessHourDto> getBusinessHours() {
        Long shopId = currentOwnerService.requireShopId();
        return businessHourRepository.findByShopIdOrderByDayOfWeekAsc(shopId)
            .stream()
            .map(h -> new BusinessHourDto(h.getDayOfWeek(), h.isClosed(), h.getOpenTime(), h.getCloseTime()))
            .toList();
    }

    @Transactional
    public List<BusinessHourDto> updateBusinessHours(UpdateBusinessHoursRequest req) {
        Shop shop = currentOwnerService.requireShop();
        Map<Short, BusinessHour> existing = new HashMap<>();
        for (BusinessHour bh : businessHourRepository.findByShopIdOrderByDayOfWeekAsc(shop.getId())) {
            existing.put(bh.getDayOfWeek(), bh);
        }

        Set<Short> seen = new HashSet<>();
        for (BusinessHourDto dto : req.hours()) {
            if (!seen.add(dto.dayOfWeek())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "DUPLICATE_DAY", "Ngày trong tuần bị trùng lặp.");
            }
            if (!dto.closed()) {
                if (dto.openTime() == null || dto.closeTime() == null) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_HOURS", "Vui lòng chọn giờ mở cửa và đóng cửa.");
                }
                if (!dto.openTime().isBefore(dto.closeTime())) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_HOURS", "Giờ mở cửa phải trước giờ đóng cửa.");
                }
            }
            BusinessHour bh = existing.computeIfAbsent(dto.dayOfWeek(), d -> {
                BusinessHour created = new BusinessHour();
                created.setShop(shop);
                created.setDayOfWeek(d);
                return created;
            });
            bh.setClosed(dto.closed());
            bh.setOpenTime(dto.closed() ? null : dto.openTime());
            bh.setCloseTime(dto.closed() ? null : dto.closeTime());
            businessHourRepository.save(bh);
        }
        return getBusinessHours();
    }

    @Transactional(readOnly = true)
    public List<DayOffResponse> listDaysOff() {
        Shop shop = currentOwnerService.requireShop();
        LocalDate today = LocalDate.now(ZoneId.of(shop.getTimezone()));
        return shopDayOffRepository.findByShopIdAndOffDateGreaterThanEqualOrderByOffDateAsc(shop.getId(), today)
            .stream()
            .map(d -> new DayOffResponse(d.getId(), d.getOffDate(), d.getReason()))
            .toList();
    }

    @Transactional
    public DayOffResponse addDayOff(DayOffRequest req) {
        Shop shop = currentOwnerService.requireShop();
        LocalDate today = LocalDate.now(ZoneId.of(shop.getTimezone()));
        if (req.offDate().isBefore(today)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Không thể thêm ngày nghỉ trong quá khứ.");
        }
        if (shopDayOffRepository.existsByShopIdAndOffDate(shop.getId(), req.offDate())) {
            throw new ApiException(HttpStatus.CONFLICT, "DAY_OFF_EXISTS", "Ngày nghỉ này đã tồn tại.");
        }
        ShopDayOff dayOff = new ShopDayOff();
        dayOff.setShop(shop);
        dayOff.setOffDate(req.offDate());
        dayOff.setReason(trimToNull(req.reason()));
        dayOff = shopDayOffRepository.save(dayOff);
        return new DayOffResponse(dayOff.getId(), dayOff.getOffDate(), dayOff.getReason());
    }

    @Transactional
    public void deleteDayOff(Long id) {
        Long shopId = currentOwnerService.requireShopId();
        ShopDayOff dayOff = shopDayOffRepository.findByIdAndShopId(id, shopId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DAY_OFF_NOT_FOUND", "Không tìm thấy ngày nghỉ."));
        shopDayOffRepository.delete(dayOff);
    }

    private ShopSettingsResponse toResponse(Shop shop) {
        return new ShopSettingsResponse(
            shop.getId(),
            shop.getName(),
            shop.getSlug(),
            shop.getDescription(),
            shop.getPhone(),
            shop.getAddress(),
            shop.getTimezone(),
            shop.getSlotStepMin(),
            shop.isActive()
        );
    }

    private static String trimToNull(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
