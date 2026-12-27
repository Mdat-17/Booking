package vn.datlich.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import vn.datlich.entity.Shop;
import vn.datlich.exception.ApiException;
import vn.datlich.repository.ShopRepository;

@Component
public class CurrentOwnerService {

    private final ShopRepository shopRepository;

    public CurrentOwnerService(ShopRepository shopRepository) {
        this.shopRepository = shopRepository;
    }

    public AuthPrincipal requirePrincipal() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthPrincipal principal)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Vui lòng đăng nhập để tiếp tục.");
        }
        return principal;
    }

    public Shop requireShop() {
        AuthPrincipal principal = requirePrincipal();
        return shopRepository.findByOwnerId(principal.userId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "SHOP_NOT_FOUND", "Không tìm thấy cửa hàng của tài khoản này."));
    }

    public Long requireShopId() {
        return requireShop().getId();
    }
}
