package vn.datlich.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import vn.datlich.dto.BookingDtos.*;
import vn.datlich.entity.*;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.*;
import vn.datlich.security.CurrentOwnerService;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock private ShopRepository shopRepository;
    @Mock private ServiceRepository serviceRepository;
    @Mock private BusinessHourRepository businessHourRepository;
    @Mock private ShopDayOffRepository shopDayOffRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private CurrentOwnerService currentOwnerService;

    private BookingService bookingService;
    private Shop shop;
    private ServiceItem service;
    private LocalDate tomorrow;

    @BeforeEach
    void setUp() {
        bookingService = new BookingService(
            shopRepository, serviceRepository, businessHourRepository,
            shopDayOffRepository, bookingRepository, currentOwnerService
        );
        shop = new Shop();
        ReflectionTestUtils.setField(shop, "id", 10L);
        shop.setName("Nails Xinh");
        shop.setSlug("nails-xinh");
        shop.setTimezone("Asia/Ho_Chi_Minh");
        shop.setSlotStepMin(30);
        shop.setActive(true);

        service = new ServiceItem();
        ReflectionTestUtils.setField(service, "id", 20L);
        service.setShop(shop);
        service.setName("Sơn gel cơ bản");
        service.setPriceVnd(180000L);
        service.setDurationMinutes(45);
        service.setActive(true);

        tomorrow = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1);
    }

    @Test
    void getAvailableSlots_excludesOverlappingAndRespectsClosingTime() {
        BusinessHour bh = new BusinessHour();
        bh.setShop(shop);
        bh.setDayOfWeek((short) tomorrow.getDayOfWeek().getValue());
        bh.setClosed(false);
        bh.setOpenTime(LocalTime.of(9, 0));
        bh.setCloseTime(LocalTime.of(12, 0));

        ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
        Booking existing = new Booking();
        existing.setStartsAt(tomorrow.atTime(9, 30).atZone(zone).toInstant());
        existing.setEndsAt(tomorrow.atTime(10, 15).atZone(zone).toInstant());
        existing.setStatus(BookingStatus.CONFIRMED);

        when(shopRepository.findBySlugAndActiveTrue("nails-xinh")).thenReturn(Optional.of(shop));
        when(serviceRepository.findByIdAndShopIdAndActiveTrue(20L, 10L)).thenReturn(Optional.of(service));
        when(shopDayOffRepository.existsByShopIdAndOffDate(10L, tomorrow)).thenReturn(false);
        when(businessHourRepository.findByShopIdAndDayOfWeek(10L, (short) tomorrow.getDayOfWeek().getValue()))
            .thenReturn(Optional.of(bh));
        when(bookingRepository.findActiveOverlapping(eq(10L), any(), any(), any())).thenReturn(List.of(existing));

        AvailableSlotsResponse res = bookingService.getAvailableSlots("nails-xinh", 20L, tomorrow);

        // 09:00-09:45 overlaps 09:30-10:15 -> excluded
        // 09:30-10:15 overlaps -> excluded
        // 10:00-10:45 overlaps -> excluded
        // 10:30-11:15 free -> included
        // 11:00-11:45 free -> included
        // 11:30-12:15 exceeds 12:00 -> excluded
        assertThat(res.slots()).extracting(SlotItem::startTime).containsExactly("10:30", "11:00");
    }

    @Test
    void getAvailableSlots_returnsEmptyOnDayOff() {
        when(shopRepository.findBySlugAndActiveTrue("nails-xinh")).thenReturn(Optional.of(shop));
        when(serviceRepository.findByIdAndShopIdAndActiveTrue(20L, 10L)).thenReturn(Optional.of(service));
        when(shopDayOffRepository.existsByShopIdAndOffDate(10L, tomorrow)).thenReturn(true);

        AvailableSlotsResponse res = bookingService.getAvailableSlots("nails-xinh", 20L, tomorrow);

        assertThat(res.slots()).isEmpty();
        assertThat(res.unavailableReason()).contains("nghỉ");
    }

    @Test
    void createPublicBooking_locksShopAndSavesSnapshots() {
        BusinessHour bh = new BusinessHour();
        bh.setShop(shop);
        bh.setDayOfWeek((short) tomorrow.getDayOfWeek().getValue());
        bh.setClosed(false);
        bh.setOpenTime(LocalTime.of(9, 0));
        bh.setCloseTime(LocalTime.of(20, 0));

        when(shopRepository.findActiveBySlugForUpdate("nails-xinh")).thenReturn(Optional.of(shop));
        when(serviceRepository.findByIdAndShopIdAndActiveTrue(20L, 10L)).thenReturn(Optional.of(service));
        when(shopDayOffRepository.existsByShopIdAndOffDate(10L, tomorrow)).thenReturn(false);
        when(businessHourRepository.findByShopIdAndDayOfWeek(10L, (short) tomorrow.getDayOfWeek().getValue()))
            .thenReturn(Optional.of(bh));
        when(bookingRepository.findActiveOverlapping(eq(10L), any(), any(), any())).thenReturn(List.of());
        when(bookingRepository.existsByBookingCode(anyString())).thenReturn(false);
        when(bookingRepository.saveAndFlush(any(Booking.class))).thenAnswer(inv -> inv.getArgument(0));

        var req = new CreatePublicBookingRequest(
            20L, tomorrow, LocalTime.of(10, 0), "Nguyễn Minh Anh", "0909 123 456", "Mẫu hoa nhẹ"
        );
        PublicBookingConfirmation res = bookingService.createPublicBooking("nails-xinh", req);

        verify(shopRepository).findActiveBySlugForUpdate("nails-xinh");
        ArgumentCaptor<Booking> captor = ArgumentCaptor.forClass(Booking.class);
        verify(bookingRepository).saveAndFlush(captor.capture());

        assertThat(captor.getValue().getCustomerPhone()).isEqualTo("0909123456");
        assertThat(captor.getValue().getServicePriceSnapshot()).isEqualTo(180000L);
        assertThat(res.status()).isEqualTo(BookingStatus.PENDING);
        assertThat(res.endTime()).isEqualTo("10:45");
        assertThat(res.bookingCode()).startsWith("DL-");
    }

    @Test
    void createPublicBooking_rejectsOverlapWithConflict() {
        BusinessHour bh = new BusinessHour();
        bh.setShop(shop);
        bh.setDayOfWeek((short) tomorrow.getDayOfWeek().getValue());
        bh.setClosed(false);
        bh.setOpenTime(LocalTime.of(9, 0));
        bh.setCloseTime(LocalTime.of(20, 0));

        Booking conflict = new Booking();
        when(shopRepository.findActiveBySlugForUpdate("nails-xinh")).thenReturn(Optional.of(shop));
        when(serviceRepository.findByIdAndShopIdAndActiveTrue(20L, 10L)).thenReturn(Optional.of(service));
        when(shopDayOffRepository.existsByShopIdAndOffDate(10L, tomorrow)).thenReturn(false);
        when(businessHourRepository.findByShopIdAndDayOfWeek(10L, (short) tomorrow.getDayOfWeek().getValue()))
            .thenReturn(Optional.of(bh));
        when(bookingRepository.findActiveOverlapping(eq(10L), any(), any(), any())).thenReturn(List.of(conflict));

        var req = new CreatePublicBookingRequest(
            20L, tomorrow, LocalTime.of(10, 0), "Trần Thảo", "0912345678", null
        );
        assertThatThrownBy(() -> bookingService.createPublicBooking("nails-xinh", req))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo("SLOT_UNAVAILABLE");
    }

    @Test
    void findCustomerBookingsByPhone_normalizesPhoneAndMapsBookingDetails() {
        Booking booking = new Booking();
        booking.setShop(shop);
        booking.setBookingCode("DL-ABC234");
        booking.setServiceNameSnapshot("Sơn gel cơ bản");
        booking.setServicePriceSnapshot(180000L);
        booking.setDurationMinSnapshot(45);
        booking.setStartsAt(tomorrow.atTime(10, 0).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
        booking.setEndsAt(tomorrow.atTime(10, 45).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant());
        booking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findByCustomerPhoneInOrderByStartsAtDesc(
            List.of("0909123456", "+84909123456")
        )).thenReturn(List.of(booking));

        List<CustomerBookingResponse> results = bookingService.findCustomerBookingsByPhone("0909 123 456");

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.bookingCode()).isEqualTo("DL-ABC234");
            assertThat(result.shopName()).isEqualTo("Nails Xinh");
            assertThat(result.date()).isEqualTo(tomorrow);
            assertThat(result.startTime()).isEqualTo("10:00");
            assertThat(result.endTime()).isEqualTo("10:45");
            assertThat(result.status()).isEqualTo(BookingStatus.CONFIRMED);
        });
    }

    @Test
    void findCustomerBookingsByPhone_rejectsInvalidPhone() {
        assertThatThrownBy(() -> bookingService.findCustomerBookingsByPhone("not-a-phone"))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo("INVALID_PHONE");

        verifyNoInteractions(bookingRepository);
    }

    @Test
    void updateBookingStatus_rejectsInvalidTransition() {
        Booking booking = new Booking();
        ReflectionTestUtils.setField(booking, "id", 5L);
        booking.setShop(shop);
        booking.setService(service);
        booking.setStatus(BookingStatus.CANCELLED);

        when(currentOwnerService.requireShop()).thenReturn(shop);
        when(bookingRepository.findByIdAndShopId(5L, 10L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> bookingService.updateBookingStatus(5L, BookingStatus.CONFIRMED))
            .isInstanceOf(ApiException.class)
            .extracting("code")
            .isEqualTo("INVALID_STATUS_TRANSITION");
    }

    @Test
    void statusTransitions_matchRules() {
        assertThat(BookingStatus.PENDING.canTransitionTo(BookingStatus.CONFIRMED)).isTrue();
        assertThat(BookingStatus.PENDING.canTransitionTo(BookingStatus.REJECTED)).isTrue();
        assertThat(BookingStatus.PENDING.canTransitionTo(BookingStatus.CANCELLED)).isTrue();
        assertThat(BookingStatus.PENDING.canTransitionTo(BookingStatus.COMPLETED)).isFalse();
        assertThat(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.COMPLETED)).isTrue();
        assertThat(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.CANCELLED)).isTrue();
        assertThat(BookingStatus.CONFIRMED.canTransitionTo(BookingStatus.REJECTED)).isFalse();
        assertThat(BookingStatus.COMPLETED.canTransitionTo(BookingStatus.CANCELLED)).isFalse();
        assertThat(BookingStatus.REJECTED.canTransitionTo(BookingStatus.CONFIRMED)).isFalse();
    }

    @Test
    void slugify_handlesVietnameseDiacritics() {
        assertThat(AuthService.slugify("Tiệm Nail Đẹp & Spa Quận 1")).isEqualTo("tiem-nail-dep-spa-quan-1");
    }
}
