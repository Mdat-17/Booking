package vn.datlich.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
        @NotBlank(message = "Vui lòng nhập họ tên")
        @Size(max = 120, message = "Họ tên tối đa 120 ký tự")
        String fullName,

        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không hợp lệ")
        @Size(max = 255)
        String email,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        @Size(min = 8, max = 72, message = "Mật khẩu phải từ 8 đến 72 ký tự")
        String password,

        @NotBlank(message = "Vui lòng nhập tên tiệm")
        @Size(max = 150, message = "Tên tiệm tối đa 150 ký tự")
        String shopName,

        @Size(max = 100, message = "Đường dẫn tối đa 100 ký tự")
        @Pattern(regexp = "^$|^[a-z0-9]+(?:-[a-z0-9]+)*$", message = "Đường dẫn chỉ gồm chữ thường không dấu, số và dấu gạch ngang")
        String slug,

        @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
        String phone
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Vui lòng nhập email")
        @Email(message = "Email không hợp lệ")
        String email,

        @NotBlank(message = "Vui lòng nhập mật khẩu")
        String password
    ) {}

    public record AuthUserResponse(
        Long userId,
        String fullName,
        String email,
        String role,
        Long shopId,
        String shopName,
        String shopSlug
    ) {}

    public record AuthSession(AuthUserResponse user, String token) {}
}
