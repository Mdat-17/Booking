package vn.datlich.web;

import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import vn.datlich.dto.AuthDtos.*;
import vn.datlich.exception.ApiException;
import vn.datlich.security.JwtService;
import vn.datlich.service.AuthService;
import vn.datlich.service.EmailService;

import java.time.Duration;

@Controller
public class WebAuthController {

    private static final Logger log = LoggerFactory.getLogger(WebAuthController.class);

    private final AuthService authService;
    private final JwtService jwtService;
    private final String cookieName;
    private final boolean cookieSecure;
    private final EmailService emailService;
    private final String publicBaseUrl;
    private final boolean emailEnabled;

    public WebAuthController(
            AuthService authService,
            JwtService jwtService,
            @Value("${app.cookie.name:datlich_token}") String cookieName,
            @Value("${app.cookie.secure:false}") boolean cookieSecure,
            EmailService emailService,
            @Value("${app.public-url:http://localhost:8080}") String publicBaseUrl,
            @Value("${app.email.enabled:true}") boolean emailEnabled
    ) {
        this.authService = authService;
        this.jwtService = jwtService;
        this.cookieName = cookieName;
        this.cookieSecure = cookieSecure;
        this.emailService = emailService;
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
        this.emailEnabled = emailEnabled;
    }

    @GetMapping("/")
    public String landing() {
        return "index";
    }

    @GetMapping("/login")
    public String loginForm() {
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam String email,
            @RequestParam String password,
            HttpServletResponse response,
            Model model
    ) {
        try {
            AuthSession session = authService.login(new LoginRequest(email, password));
            setAuthCookie(response, session.token());
            if ("ADMIN".equals(session.user().role())) {
                return "redirect:/admin";
            }
            return "redirect:/dashboard";
        } catch (ApiException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("email", email);
            return "auth/login";
        }
    }

    @GetMapping("/register")
    public String registerForm() {
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam String fullName,
            @RequestParam String shopName,
            @RequestParam(required = false, defaultValue = "") String slug,
            @RequestParam(required = false, defaultValue = "") String phone,
            @RequestParam String email,
            @RequestParam String password,
            HttpServletResponse response,
            Model model
            ) {
        if (password == null || password.length() < 8) {
            model.addAttribute("error", "Mật khẩu phải từ 8 đến 72 ký tự.");
            keepRegisterFields(model, fullName, shopName, slug, phone, email);
            return "auth/register";
        }
        try {
            AuthSession session = authService.register(
                new RegisterRequest(fullName, email, password, shopName, slug, phone)
            );
            setAuthCookie(response, session.token());

            var user = session.user();
            if (emailEnabled) {
                emailService.sendEmail(
                    user.email(),
                    "Đăng kí dùng thử",
                    "Xin chào " + user.fullName() + ",\n\n" +
                    "Cảm ơn bạn đã đăng ký nền tảng quản lý và đặt lịch hẹn của chúng tôi!\n\n" +
                    "Cơ sở " + user.shopName() + " đã được kích hoạt 1 tháng dùng thử miễn phí.\n\n" +
                    "Bạn có thể trải nghiệm các tính năng:\n" +
                    "- Tạo trang đặt lịch trực tuyến riêng.\n" +
                    "- Quản lý lịch hẹn và khách hàng.\n" +
                    "- Quản lý dịch vụ, giá cả và thời lượng.\n" +
                    "- Theo dõi lịch hẹn, hạn chế trùng lịch.\n" +
                    "- Thống kê hoạt động kinh doanh.\n\n" +
                    "Trang đặt lịch của bạn:\n" +
                    publicBaseUrl + "/booking/" + user.shopSlug() + "\n\n" +
                    "Chúc bạn có trải nghiệm thuận lợi và hiệu quả!\n\n" +
                    "Trân trọng,\n" +
                    "Đội ngũ nền tảng đặt lịch hẹn"
                );
            } else {
                log.info("Registration email is disabled; skipping welcome email");
            }

            return "redirect:/dashboard/services";
        } catch (ApiException ex) {
            model.addAttribute("error", ex.getMessage());
            keepRegisterFields(model, fullName, shopName, slug, phone, email);
            return "auth/register";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpServletResponse response) {
        ResponseCookie clear = ResponseCookie.from(cookieName, "")
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/")
            .maxAge(0)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, clear.toString());
        return "redirect:/login";
    }

    private void setAuthCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(cookieName, token)
            .httpOnly(true)
            .secure(cookieSecure)
            .sameSite("Lax")
            .path("/")
            .maxAge(Duration.ofSeconds(jwtService.getExpirationSeconds()))
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void keepRegisterFields(
            Model model, String fullName, String shopName, String slug, String phone, String email
    ) {
        model.addAttribute("fullName", fullName);
        model.addAttribute("shopName", shopName);
        model.addAttribute("slug", slug);
        model.addAttribute("phone", phone);
        model.addAttribute("email", email);
    }
}
