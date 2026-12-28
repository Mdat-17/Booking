package vn.datlich.dto;

import jakarta.validation.constraints.*;
import vn.datlich.dto.ServiceDtos.PublicServiceResponse;
import vn.datlich.dto.ShopDtos.BusinessHourDto;
import vn.datlich.entity.BookingStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record PublicShopResponse(
        String name,
        String slug,
        String description,
        String phone,
        String address,
        String timezone,
        Integer slotStepMin,
        List<PublicServiceResponse> services,
        List<BusinessHourDto> businessHours,
        List<LocalDate> daysOff
    ) {}

    public record SlotItem(
        String startTime,
        String endTime,
        Instant startsAt,
        Instant endsAt
    ) {}

    public record AvailableSlotsResponse(
        LocalDate date,
        Long serviceId,
        Integer durationMinutes,
        String unavailableReason,
        List<SlotItem> slots
    ) {}

    public record CreatePublicBookingRequest(
        @NotNull(message = "Vui lòng chọn dịch vụ")
        Long serviceId,

        @NotNull(message = "Vui lòng chọn ngày đặt lịch")
        LocalDate date,

        @NotNull(message = "Vui lòng chọn giờ đặt lịch")
        LocalTime startTime,

        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(min = 2, max = 120, message = "Họ tên phải từ 2 đến 120 ký tự")
        String customerName,

        @NotBlank(message = "Vui lòng nhập số điện thoại")
        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String customerPhone,

        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        String note
    ) {}

    public record PublicBookingConfirmation(
        String bookingCode,
        String shopName,
        String shopSlug,
        String shopPhone,
        String shopAddress,
        String serviceName,
        Long servicePriceVnd,
        Integer durationMinutes,
        LocalDate date,
        String startTime,
        String endTime,
        String customerName,
        String customerPhone,
        String note,
        BookingStatus status
    ) {}

    public record CustomerBookingResponse(
        String bookingCode,
        String shopName,
        String serviceName,
        Long servicePriceVnd,
        LocalDate date,
        String startTime,
        String endTime,
        BookingStatus status
    ) {}

    public record OwnerBookingResponse(
        Long id,
        String bookingCode,
        Long serviceId,
        String serviceName,
        Long servicePriceVnd,
        Integer durationMinutes,
        String customerName,
        String customerPhone,
        String note,
        LocalDate date,
        String startTime,
        String endTime,
        Instant startsAt,
        Instant endsAt,
        BookingStatus status,
        Instant createdAt
    ) {}

    public record UpdateBookingStatusRequest(
        @NotNull(message = "Vui lòng chọn trạng thái mới")
        BookingStatus status
    ) {}

    public record DashboardSummaryResponse(
        LocalDate today,
        long todayBookings,
        long weekBookings,
        long pendingTotal,
        long todayPending,
        long todayConfirmed,
        long todayCompleted,
        long todayCancelledOrRejected,
        long estimatedRevenueTodayVnd,
        long estimatedRevenueWeekVnd,
        long completedRevenueWeekVnd,
        List<OwnerBookingResponse> upcomingBookings
    ) {}
}
