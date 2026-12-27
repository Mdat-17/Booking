package vn.datlich.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class ServiceDtos {
    private ServiceDtos() {}

    public record ServiceRequest(
        @NotBlank(message = "Vui lòng nhập tên dịch vụ")
        @Size(max = 150, message = "Tên dịch vụ tối đa 150 ký tự")
        String name,

        @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
        String description,

        @NotNull(message = "Vui lòng nhập giá dịch vụ")
        @Min(value = 0, message = "Giá dịch vụ không được âm")
        @Max(value = 100_000_000L, message = "Giá dịch vụ quá lớn")
        Long priceVnd,

        @NotNull(message = "Vui lòng nhập thời lượng")
        @Min(value = 5, message = "Thời lượng tối thiểu 5 phút")
        @Max(value = 480, message = "Thời lượng tối đa 480 phút")
        Integer durationMinutes,

        Boolean active
    ) {}

    public record ServiceResponse(
        Long id,
        String name,
        String description,
        Long priceVnd,
        Integer durationMinutes,
        boolean active,
        Instant createdAt,
        Instant updatedAt
    ) {}

    public record PublicServiceResponse(
        Long id,
        String name,
        String description,
        Long priceVnd,
        Integer durationMinutes
    ) {}

    public record DeleteServiceResponse(
        Long id,
        boolean archived,
        String message
    ) {}
}
