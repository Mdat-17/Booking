package vn.datlich.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datlich.dto.ServiceDtos.*;
import vn.datlich.entity.ServiceItem;
import vn.datlich.entity.Shop;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.BookingRepository;
import vn.datlich.repository.ServiceRepository;
import vn.datlich.security.CurrentOwnerService;

import java.util.List;

@Service
public class ServiceCatalogService {

    private final ServiceRepository serviceRepository;
    private final BookingRepository bookingRepository;
    private final CurrentOwnerService currentOwnerService;

    public ServiceCatalogService(
            ServiceRepository serviceRepository,
            BookingRepository bookingRepository,
            CurrentOwnerService currentOwnerService
    ) {
        this.serviceRepository = serviceRepository;
        this.bookingRepository = bookingRepository;
        this.currentOwnerService = currentOwnerService;
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listOwnerServices() {
        Long shopId = currentOwnerService.requireShopId();
        return serviceRepository.findByShopIdOrderByActiveDescNameAsc(shopId)
            .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ServiceResponse create(ServiceRequest req) {
        Shop shop = currentOwnerService.requireShop();
        ServiceItem item = new ServiceItem();
        item.setShop(shop);
        apply(item, req);
        item.setActive(req.active() == null || req.active());
        return toResponse(serviceRepository.save(item));
    }

    @Transactional
    public ServiceResponse update(Long serviceId, ServiceRequest req) {
        Long shopId = currentOwnerService.requireShopId();
        ServiceItem item = serviceRepository.findByIdAndShopId(serviceId, shopId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ."));
        apply(item, req);
        if (req.active() != null) {
            item.setActive(req.active());
        }
        return toResponse(serviceRepository.save(item));
    }

    @Transactional
    public DeleteServiceResponse delete(Long serviceId) {
        Long shopId = currentOwnerService.requireShopId();
        ServiceItem item = serviceRepository.findByIdAndShopId(serviceId, shopId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ."));

        if (bookingRepository.existsByServiceId(serviceId)) {
            item.setActive(false);
            serviceRepository.save(item);
            return new DeleteServiceResponse(serviceId, true, "Dịch vụ đã có lịch đặt nên được chuyển sang trạng thái tạm ngưng.");
        }
        serviceRepository.delete(item);
        return new DeleteServiceResponse(serviceId, false, "Đã xóa dịch vụ.");
    }

    private void apply(ServiceItem item, ServiceRequest req) {
        item.setName(req.name().trim());
        String desc = req.description() == null ? null : req.description().trim();
        item.setDescription((desc == null || desc.isEmpty()) ? null : desc);
        item.setPriceVnd(req.priceVnd());
        item.setDurationMinutes(req.durationMinutes());
    }

    private ServiceResponse toResponse(ServiceItem item) {
        return new ServiceResponse(
            item.getId(),
            item.getName(),
            item.getDescription(),
            item.getPriceVnd(),
            item.getDurationMinutes(),
            item.isActive(),
            item.getCreatedAt(),
            item.getUpdatedAt()
        );
    }
}
