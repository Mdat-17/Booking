package vn.datlich.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datlich.dto.BookingDtos.*;
import vn.datlich.dto.ServiceDtos.PublicServiceResponse;
import vn.datlich.dto.ShopDtos.BusinessHourDto;
import vn.datlich.entity.*;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.*;
import vn.datlich.security.CurrentOwnerService;

import java.security.SecureRandom;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class BookingService {

    private static final Set<BookingStatus> BLOCKING_STATUSES =
        EnumSet.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);
    private static final Set<BookingStatus> REVENUE_STATUSES =
        EnumSet.of(BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private static final Pattern VN_PHONE = Pattern.compile("^(0|\\+84)\\d{8,10}$");
    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int MAX_ADVANCE_DAYS = 90;
    private static final int MIN_LEAD_MINUTES = 15;

    private final ShopRepository shopRepository;
    private final ServiceRepository serviceRepository;
    private final BusinessHourRepository businessHourRepository;
    private final ShopDayOffRepository shopDayOffRepository;
    private final BookingRepository bookingRepository;
    private final CurrentOwnerService currentOwnerService;

    public BookingService(
            ShopRepository shopRepository,
            ServiceRepository serviceRepository,
            BusinessHourRepository businessHourRepository,
            ShopDayOffRepository shopDayOffRepository,
            BookingRepository bookingRepository,
            CurrentOwnerService currentOwnerService
    ) {
        this.shopRepository = shopRepository;
        this.serviceRepository = serviceRepository;
        this.businessHourRepository = businessHourRepository;
        this.shopDayOffRepository = shopDayOffRepository;
        this.bookingRepository = bookingRepository;
        this.currentOwnerService = currentOwnerService;
    }

    @Transactional(readOnly = true)
    public PublicShopResponse getPublicShop(String slug) {
        Shop shop = findActiveShopBySlug(slug);
        LocalDate today = LocalDate.now(ZoneId.of(shop.getTimezone()));

        List<PublicServiceResponse> services = serviceRepository
            .findByShopIdAndActiveTrueOrderByNameAsc(shop.getId())
            .stream()
            .map(s -> new PublicServiceResponse(s.getId(), s.getName(), s.getDescription(), s.getPriceVnd(), s.getDurationMinutes()))
            .toList();

        List<BusinessHourDto> hours = businessHourRepository
            .findByShopIdOrderByDayOfWeekAsc(shop.getId())
            .stream()
            .map(h -> new BusinessHourDto(h.getDayOfWeek(), h.isClosed(), h.getOpenTime(), h.getCloseTime()))
            .toList();

        List<LocalDate> daysOff = shopDayOffRepository
            .findByShopIdAndOffDateGreaterThanEqualOrderByOffDateAsc(shop.getId(), today)
            .stream()
            .map(ShopDayOff::getOffDate)
            .toList();

        return new PublicShopResponse(
            shop.getName(),
            shop.getSlug(),
            shop.getDescription(),
            shop.getPhone(),
            shop.getAddress(),
            shop.getTimezone(),
            shop.getSlotStepMin(),
            services,
            hours,
            daysOff
        );
    }

    @Transactional(readOnly = true)
    public AvailableSlotsResponse getAvailableSlots(String slug, Long serviceId, LocalDate date) {
        Shop shop = findActiveShopBySlug(slug);
        ServiceItem service = serviceRepository.findByIdAndShopIdAndActiveTrue(serviceId, shop.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Không tìm thấy dịch vụ đang mở đặt."));

        ZoneId zone = ZoneId.of(shop.getTimezone());
        LocalDate today = LocalDate.now(zone);

        if (date.isBefore(today)) {
            return new AvailableSlotsResponse(date, service.getId(), service.getDurationMinutes(), "Ngày đã qua", List.of());
        }
        if (date.isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            return new AvailableSlotsResponse(date, service.getId(), service.getDurationMinutes(), "Chỉ hỗ trợ đặt lịch trước tối đa " + MAX_ADVANCE_DAYS + " ngày", List.of());
        }
        if (shopDayOffRepository.existsByShopIdAndOffDate(shop.getId(), date)) {
            return new AvailableSlotsResponse(date, service.getId(), service.getDurationMinutes(), "Tiệm nghỉ vào ngày này", List.of());
        }

        short dow = (short) date.getDayOfWeek().getValue();
        BusinessHour bh = businessHourRepository.findByShopIdAndDayOfWeek(shop.getId(), dow).orElse(null);
        if (bh == null || bh.isClosed() || bh.getOpenTime() == null || bh.getCloseTime() == null) {
            return new AvailableSlotsResponse(date, service.getId(), service.getDurationMinutes(), "Tiệm đóng cửa vào ngày này", List.of());
        }

        Instant dayStart = date.atTime(bh.getOpenTime()).atZone(zone).toInstant();
        Instant dayEnd = date.atTime(bh.getCloseTime()).atZone(zone).toInstant();
        List<Booking> existing = bookingRepository.findActiveOverlapping(shop.getId(), dayStart, dayEnd, BLOCKING_STATUSES);

        int durationMin = service.getDurationMinutes();
        int stepMin = shop.getSlotStepMin();
        Instant earliestAllowed = Instant.now().plus(Duration.ofMinutes(MIN_LEAD_MINUTES));

        List<SlotItem> slots = new ArrayList<>();
        LocalTime cursor = bh.getOpenTime();
        LocalTime closeTime = bh.getCloseTime();

        while (true) {
            LocalDateTime startDt = date.atTime(cursor);
            LocalDateTime endDt = startDt.plusMinutes(durationMin);
            if (endDt.toLocalDate().isAfter(date) || endDt.toLocalTime().isAfter(closeTime)) {
                break;
            }
            Instant slotStart = startDt.atZone(zone).toInstant();
            Instant slotEnd = endDt.atZone(zone).toInstant();

            boolean notPast = !slotStart.isBefore(earliestAllowed);
            boolean noOverlap = existing.stream()
                .noneMatch(b -> slotStart.isBefore(b.getEndsAt()) && slotEnd.isAfter(b.getStartsAt()));

            if (notPast && noOverlap) {
                slots.add(new SlotItem(
                    cursor.format(HH_MM),
                    endDt.toLocalTime().format(HH_MM),
                    slotStart,
                    slotEnd
                ));
            }

            LocalTime nextCursor = cursor.plusMinutes(stepMin);
            if (!nextCursor.isAfter(cursor)) {
                break;
            }
            cursor = nextCursor;
        }

        String reason = slots.isEmpty() ? "Hết khung giờ trống trong ngày này" : null;
        return new AvailableSlotsResponse(date, service.getId(), durationMin, reason, slots);
    }

    @Transactional
    public PublicBookingConfirmation createPublicBooking(String slug, CreatePublicBookingRequest req) {
        // Lock shop row so concurrent bookings for this shop serialize cleanly
        Shop shop = shopRepository.findActiveBySlugForUpdate(slug.trim().toLowerCase())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng."));

        ServiceItem service = serviceRepository.findByIdAndShopIdAndActiveTrue(req.serviceId(), shop.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "Dịch vụ không tồn tại hoặc đã tạm ngưng."));

        String normalizedPhone = normalizePhone(req.customerPhone());
        if (!VN_PHONE.matcher(normalizedPhone).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", "Số điện thoại Việt Nam không hợp lệ.");
        }

        ZoneId zone = ZoneId.of(shop.getTimezone());
        LocalDate today = LocalDate.now(zone);
        LocalDate date = req.date();
        LocalTime startTime = req.startTime();

        if (date.isBefore(today)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Không thể đặt lịch cho ngày đã qua.");
        }
        if (date.isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DATE_TOO_FAR", "Chỉ hỗ trợ đặt lịch trước tối đa " + MAX_ADVANCE_DAYS + " ngày.");
        }
        if (shopDayOffRepository.existsByShopIdAndOffDate(shop.getId(), date)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SHOP_DAY_OFF", "Tiệm nghỉ vào ngày bạn chọn.");
        }

        short dow = (short) date.getDayOfWeek().getValue();
        BusinessHour bh = businessHourRepository.findByShopIdAndDayOfWeek(shop.getId(), dow)
            .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "SHOP_CLOSED", "Tiệm đóng cửa vào ngày bạn chọn."));
        if (bh.isClosed() || bh.getOpenTime() == null || bh.getCloseTime() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SHOP_CLOSED", "Tiệm đóng cửa vào ngày bạn chọn.");
        }

        long minutesFromOpen = Duration.between(bh.getOpenTime(), startTime).toMinutes();
        if (minutesFromOpen < 0 || startTime.getSecond() != 0 || startTime.getNano() != 0
                || minutesFromOpen % shop.getSlotStepMin() != 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SLOT", "Khung giờ bắt đầu không hợp lệ.");
        }

        LocalDateTime startDt = date.atTime(startTime);
        LocalDateTime endDt = startDt.plusMinutes(service.getDurationMinutes());
        if (endDt.toLocalDate().isAfter(date) || endDt.toLocalTime().isAfter(bh.getCloseTime())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OUTSIDE_HOURS", "Dịch vụ kết thúc sau giờ đóng cửa của tiệm.");
        }

        Instant startsAt = startDt.atZone(zone).toInstant();
        Instant endsAt = endDt.atZone(zone).toInstant();
        if (startsAt.isBefore(Instant.now().plus(Duration.ofMinutes(MIN_LEAD_MINUTES)))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "SLOT_IN_PAST", "Khung giờ đã qua hoặc quá sát giờ hiện tại.");
        }

        List<Booking> overlaps = bookingRepository.findActiveOverlapping(shop.getId(), startsAt, endsAt, BLOCKING_STATUSES);
        if (!overlaps.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "SLOT_UNAVAILABLE", "Khung giờ này vừa được đặt. Vui lòng chọn giờ khác.");
        }

        Booking booking = new Booking();
        booking.setShop(shop);
        booking.setService(service);
        booking.setServiceNameSnapshot(service.getName());
        booking.setServicePriceSnapshot(service.getPriceVnd());
        booking.setDurationMinSnapshot(service.getDurationMinutes());
        booking.setCustomerName(req.customerName().trim());
        booking.setCustomerPhone(normalizedPhone);
        String note = req.note() == null ? null : req.note().trim();
        booking.setNote((note == null || note.isEmpty()) ? null : note);
        booking.setBookingCode(generateUniqueCode());
        booking.setStartsAt(startsAt);
        booking.setEndsAt(endsAt);
        booking.setStatus(BookingStatus.PENDING);

        booking = bookingRepository.saveAndFlush(booking);

        return new PublicBookingConfirmation(
            booking.getBookingCode(),
            shop.getName(),
            shop.getSlug(),
            shop.getPhone(),
            shop.getAddress(),
            booking.getServiceNameSnapshot(),
            booking.getServicePriceSnapshot(),
            booking.getDurationMinSnapshot(),
            date,
            startTime.format(HH_MM),
            endDt.toLocalTime().format(HH_MM),
            booking.getCustomerName(),
            booking.getCustomerPhone(),
            booking.getNote(),
            booking.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public List<CustomerBookingResponse> findCustomerBookingsByPhone(String phone) {
        String normalizedPhone = normalizePhone(phone);
        if (!VN_PHONE.matcher(normalizedPhone).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", "Số điện thoại Việt Nam không hợp lệ.");
        }

        List<String> phoneVariants = normalizedPhone.startsWith("+84")
            ? List.of(normalizedPhone, "0" + normalizedPhone.substring(3))
            : List.of(normalizedPhone, "+84" + normalizedPhone.substring(1));

        return bookingRepository.findByCustomerPhoneInOrderByStartsAtDesc(phoneVariants)
            .stream()
            .map(b -> {
                ZoneId zone = ZoneId.of(b.getShop().getTimezone());
                ZonedDateTime start = b.getStartsAt().atZone(zone);
                ZonedDateTime end = b.getEndsAt().atZone(zone);
                return new CustomerBookingResponse(
                    b.getBookingCode(),
                    b.getShop().getName(),
                    b.getServiceNameSnapshot(),
                    b.getServicePriceSnapshot(),
                    start.toLocalDate(),
                    start.toLocalTime().format(HH_MM),
                    end.toLocalTime().format(HH_MM),
                    b.getStatus()
                );
            })
            .toList();
    }

    @Transactional(readOnly = true)
    public List<OwnerBookingResponse> listOwnerBookings(LocalDate from, LocalDate to, BookingStatus status) {
        Shop shop = currentOwnerService.requireShop();
        ZoneId zone = ZoneId.of(shop.getTimezone());
        LocalDate today = LocalDate.now(zone);

        LocalDate rangeFrom = from != null ? from : today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate rangeTo = to != null ? to : rangeFrom.plusDays(6);
        if (rangeTo.isBefore(rangeFrom)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DATE_RANGE", "Ngày kết thúc phải sau hoặc bằng ngày bắt đầu.");
        }
        if (rangeTo.isAfter(rangeFrom.plusDays(93))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RANGE_TOO_LARGE", "Khoảng thời gian tối đa 93 ngày.");
        }

        Instant fromInstant = rangeFrom.atStartOfDay(zone).toInstant();
        Instant toInstant = rangeTo.plusDays(1).atStartOfDay(zone).toInstant();

        return bookingRepository.findOwnerBookings(shop.getId(), fromInstant, toInstant, status)
            .stream()
            .map(b -> toOwnerResponse(b, zone))
            .toList();
    }

    @Transactional
    public OwnerBookingResponse updateBookingStatus(Long bookingId, BookingStatus targetStatus) {
        Shop shop = currentOwnerService.requireShop();
        Booking booking = bookingRepository.findByIdAndShopId(bookingId, shop.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "Không tìm thấy lịch hẹn."));

        if (!booking.getStatus().canTransitionTo(targetStatus)) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_STATUS_TRANSITION",
                "Không thể chuyển trạng thái từ " + booking.getStatus() + " sang " + targetStatus + "."
            );
        }

        booking.setStatus(targetStatus);
        booking = bookingRepository.save(booking);
        return toOwnerResponse(booking, ZoneId.of(shop.getTimezone()));
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {
        Shop shop = currentOwnerService.requireShop();
        ZoneId zone = ZoneId.of(shop.getTimezone());
        LocalDate today = LocalDate.now(zone);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd = weekStart.plusDays(7);

        Instant todayStart = today.atStartOfDay(zone).toInstant();
        Instant tomorrowStart = today.plusDays(1).atStartOfDay(zone).toInstant();
        Instant weekStartInstant = weekStart.atStartOfDay(zone).toInstant();
        Instant weekEndInstant = weekEnd.atStartOfDay(zone).toInstant();

        long todayBookings = bookingRepository.countByShopInRange(shop.getId(), todayStart, tomorrowStart);
        long weekBookings = bookingRepository.countByShopInRange(shop.getId(), weekStartInstant, weekEndInstant);
        long pendingTotal = bookingRepository.countByShopAndStatus(shop.getId(), BookingStatus.PENDING);
        long todayPending = bookingRepository.countByShopAndStatusInRange(shop.getId(), BookingStatus.PENDING, todayStart, tomorrowStart);
        long todayConfirmed = bookingRepository.countByShopAndStatusInRange(shop.getId(), BookingStatus.CONFIRMED, todayStart, tomorrowStart);
        long todayCompleted = bookingRepository.countByShopAndStatusInRange(shop.getId(), BookingStatus.COMPLETED, todayStart, tomorrowStart);
        long todayCancelled = bookingRepository.countByShopAndStatusInRange(shop.getId(), BookingStatus.CANCELLED, todayStart, tomorrowStart);
        long todayRejected = bookingRepository.countByShopAndStatusInRange(shop.getId(), BookingStatus.REJECTED, todayStart, tomorrowStart);

        long revenueToday = bookingRepository.sumRevenueByShopAndStatusesInRange(shop.getId(), REVENUE_STATUSES, todayStart, tomorrowStart);
        long revenueWeek = bookingRepository.sumRevenueByShopAndStatusesInRange(shop.getId(), REVENUE_STATUSES, weekStartInstant, weekEndInstant);
        long completedRevenueWeek = bookingRepository.sumRevenueByShopAndStatusesInRange(shop.getId(), Set.of(BookingStatus.COMPLETED), weekStartInstant, weekEndInstant);

        List<OwnerBookingResponse> upcoming = bookingRepository
            .findOwnerBookings(shop.getId(), todayStart, weekEndInstant, null)
            .stream()
            .filter(b -> b.getStatus() == BookingStatus.PENDING || b.getStatus() == BookingStatus.CONFIRMED)
            .limit(8)
            .map(b -> toOwnerResponse(b, zone))
            .toList();

        return new DashboardSummaryResponse(
            today,
            todayBookings,
            weekBookings,
            pendingTotal,
            todayPending,
            todayConfirmed,
            todayCompleted,
            todayCancelled + todayRejected,
            revenueToday,
            revenueWeek,
            completedRevenueWeek,
            upcoming
        );
    }

    private Shop findActiveShopBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng.");
        }
        return shopRepository.findBySlugAndActiveTrue(slug.trim().toLowerCase())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng."));
    }

    private String normalizePhone(String raw) {
        return raw.replaceAll("[\\s.\\-()]", "");
    }

    private String generateUniqueCode() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder("DL-");
            for (int i = 0; i < 6; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            String code = sb.toString();
            if (!bookingRepository.existsByBookingCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Could not generate unique booking code");
    }

    private OwnerBookingResponse toOwnerResponse(Booking b, ZoneId zone) {
        ZonedDateTime start = b.getStartsAt().atZone(zone);
        ZonedDateTime end = b.getEndsAt().atZone(zone);
        return new OwnerBookingResponse(
            b.getId(),
            b.getBookingCode(),
            b.getService().getId(),
            b.getServiceNameSnapshot(),
            b.getServicePriceSnapshot(),
            b.getDurationMinSnapshot(),
            b.getCustomerName(),
            b.getCustomerPhone(),
            b.getNote(),
            start.toLocalDate(),
            start.toLocalTime().format(HH_MM),
            end.toLocalTime().format(HH_MM),
            b.getStartsAt(),
            b.getEndsAt(),
            b.getStatus(),
            b.getCreatedAt()
        );
    }
}
