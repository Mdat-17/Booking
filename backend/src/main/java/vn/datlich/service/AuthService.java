package vn.datlich.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.datlich.dto.AuthDtos.*;
import vn.datlich.entity.BusinessHour;
import vn.datlich.entity.Shop;
import vn.datlich.entity.User;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.BusinessHourRepository;
import vn.datlich.repository.ShopRepository;
import vn.datlich.repository.UserRepository;
import vn.datlich.security.AuthPrincipal;
import vn.datlich.security.CurrentOwnerService;
import vn.datlich.security.JwtService;

import java.text.Normalizer;
import java.time.LocalTime;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");
    private static final Pattern COMBINING = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");

    private final UserRepository userRepository;
    private final ShopRepository shopRepository;
    private final BusinessHourRepository businessHourRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CurrentOwnerService currentOwnerService;

    public AuthService(
            UserRepository userRepository,
            ShopRepository shopRepository,
            BusinessHourRepository businessHourRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            CurrentOwnerService currentOwnerService
    ) {
        this.userRepository = userRepository;
        this.shopRepository = shopRepository;
        this.businessHourRepository = businessHourRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.currentOwnerService = currentOwnerService;
    }

    @Transactional
    public AuthSession register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "Email này đã được đăng ký.");
        }

        String slug = resolveSlug(req.slug(), req.shopName());
        if (req.slug() != null && !req.slug().isBlank() && shopRepository.existsBySlug(slug)) {
            throw new ApiException(HttpStatus.CONFLICT, "SLUG_EXISTS", "Đường dẫn cửa hàng đã được sử dụng.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole("OWNER");
        user = userRepository.save(user);

        Shop shop = new Shop();
        shop.setOwner(user);
        shop.setName(req.shopName().trim());
        shop.setSlug(slug);
        shop.setPhone(trimToNull(req.phone()));
        shop.setTimezone("Asia/Ho_Chi_Minh");
        shop.setSlotStepMin(30);
        shop.setActive(true);
        shop = shopRepository.save(shop);

        for (short day = 1; day <= 7; day++) {
            BusinessHour bh = new BusinessHour();
            bh.setShop(shop);
            bh.setDayOfWeek(day);
            bh.setClosed(false);
            bh.setOpenTime(LocalTime.of(9, 0));
            bh.setCloseTime(LocalTime.of(20, 0));
            businessHourRepository.save(bh);
        }

        AuthPrincipal principal = new AuthPrincipal(user.getId(), shop.getId(), user.getEmail(), user.getRole());
        String token = jwtService.generateToken(principal);
        return new AuthSession(toResponse(user, shop), token);
    }

    @Transactional(readOnly = true)
    public AuthSession login(LoginRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Email hoặc mật khẩu không đúng.");
        }

        if ("ADMIN".equals(user.getRole())) {
            AuthPrincipal principal = new AuthPrincipal(user.getId(), null, user.getEmail(), user.getRole());
            String token = jwtService.generateToken(principal);
            return new AuthSession(toAdminResponse(user), token);
        }

        Shop shop = shopRepository.findByOwnerId(user.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng của tài khoản này."));

        AuthPrincipal principal = new AuthPrincipal(user.getId(), shop.getId(), user.getEmail(), user.getRole());
        String token = jwtService.generateToken(principal);
        return new AuthSession(toResponse(user, shop), token);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse me() {
        AuthPrincipal principal = currentOwnerService.requirePrincipal();
        User user = userRepository.findById(principal.userId())
            .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Phiên đăng nhập không hợp lệ."));
        if ("ADMIN".equals(user.getRole())) {
            return toAdminResponse(user);
        }
        Shop shop = shopRepository.findByOwnerId(user.getId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng."));
        return toResponse(user, shop);
    }

    private String resolveSlug(String requestedSlug, String shopName) {
        if (requestedSlug != null && !requestedSlug.isBlank()) {
            return requestedSlug.trim().toLowerCase(Locale.ROOT);
        }
        String base = slugify(shopName);
        if (base.isBlank()) {
            base = "salon";
        }
        if (base.length() > 80) {
            base = base.substring(0, 80).replaceAll("-+$", "");
        }
        String candidate = base;
        int suffix = 2;
        while (shopRepository.existsBySlug(candidate)) {
            candidate = base + "-" + suffix++;
        }
        return candidate;
    }

    public static String slugify(String input) {
        if (input == null) return "";
        String normalized = input.replace('đ', 'd').replace('Đ', 'D');
        normalized = Normalizer.normalize(normalized, Normalizer.Form.NFD);
        normalized = COMBINING.matcher(normalized).replaceAll("");
        normalized = normalized.toLowerCase(Locale.ROOT);
        normalized = NON_ALNUM.matcher(normalized).replaceAll("-");
        return normalized.replaceAll("^-+|-+$", "");
    }

    private static String trimToNull(String s) {
        if (s == null) return null;
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private AuthUserResponse toResponse(User user, Shop shop) {
        return new AuthUserResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            shop.getId(),
            shop.getName(),
            shop.getSlug()
        );
    }

    private AuthUserResponse toAdminResponse(User user) {
        return new AuthUserResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            null,
            null,
            null
        );
    }
}
