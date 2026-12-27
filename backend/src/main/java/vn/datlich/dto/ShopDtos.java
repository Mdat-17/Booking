package vn.datlich.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class ShopDtos {
    private ShopDtos() {}

    public record ShopSettingsResponse(
        Long id,
        String name,
        String slug,
        String description,
        String phone,
        String address,
        String timezone,
        Integer slotStepMin,
        boolean active
    ) {}

    public record UpdateShopRequest(
        @NotBlank(message = "Vui lòng nhập tên tiệm")
        @Size(max = 150, message = "Tên tiệm tối đa 150 ký tự")
        String name,

        @NotBlank(message = "Vui lòng nhập đường dẫn cửa hàng")
        @Size(max = 100, message = "Đường dẫn tối đa 100 ký tự")
        @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Đường dẫn chỉ gồm chữ thường không dấu, số và dấu gạch ngang")
        String slug,

        @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
        String description,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone,

        @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
        String address,

        @NotNull(message = "Vui lòng chọn khoảng cách khung giờ")
        Integer slotStepMin,

        Boolean active
    ) {}

    public record BusinessHourDto(
        @NotNull @Min(1) @Max(7)
        Short dayOfWeek,
        boolean closed,
        LocalTime openTime,
        LocalTime closeTime
    ) {}

    public record UpdateBusinessHoursRequest(
        @NotEmpty(message = "Cần cung cấp giờ làm việc")
        @Valid
        List<BusinessHourDto> hours
    ) {}

    public record DayOffRequest(
        @NotNull(message = "Vui lòng chọn ngày nghỉ")
        LocalDate offDate,
        @Size(max = 200, message = "Lý do tối đa 200 ký tự")
        String reason
    ) {}

    public record DayOffResponse(
        Long id,
        LocalDate offDate,
        String reason
    ) {}
}
