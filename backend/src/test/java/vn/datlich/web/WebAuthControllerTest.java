package vn.datlich.web;

import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.ui.Model;
import vn.datlich.dto.AuthDtos.AuthSession;
import vn.datlich.dto.AuthDtos.AuthUserResponse;
import vn.datlich.security.JwtService;
import vn.datlich.service.AuthService;
import vn.datlich.service.EmailService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WebAuthControllerTest {

    @Test
    void register_skipsEmailWhenEmailIsDisabled() {
        AuthService authService = mock(AuthService.class);
        JwtService jwtService = mock(JwtService.class);
        EmailService emailService = mock(EmailService.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        Model model = mock(Model.class);
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);
        when(authService.register(any())).thenReturn(session());

        WebAuthController controller = new WebAuthController(
            authService, jwtService, "datlich_token", true, emailService,
            "https://salon.onrender.com", false
        );

        String result = controller.register(
            "Test User", "Test Shop", "", "", "test@example.com", "password123", response, model
        );

        assertThat(result).isEqualTo("redirect:/dashboard/services");
        verifyNoInteractions(emailService);
    }

    @Test
    void registerUsesConfiguredPublicUrlInWelcomeEmail() {
        AuthService authService = mock(AuthService.class);
        JwtService jwtService = mock(JwtService.class);
        EmailService emailService = mock(EmailService.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        Model model = mock(Model.class);
        when(jwtService.getExpirationSeconds()).thenReturn(3600L);
        when(authService.register(any())).thenReturn(session());

        WebAuthController controller = new WebAuthController(
            authService, jwtService, "datlich_token", true, emailService,
            "https://salon.onrender.com/", true
        );

        controller.register(
            "Test User", "Test Shop", "", "", "test@example.com", "password123", response, model
        );

        verify(emailService).sendEmail(eq("test@example.com"), eq("Đăng kí dùng thử"),
            contains("https://salon.onrender.com/booking/test-shop"));
    }

    private AuthSession session() {
        AuthUserResponse user = new AuthUserResponse(
            1L, "Test User", "test@example.com", "OWNER", 2L, "Test Shop", "test-shop"
        );
        return new AuthSession(user, "token");
    }
}
