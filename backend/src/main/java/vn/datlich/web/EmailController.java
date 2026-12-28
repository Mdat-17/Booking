package vn.datlich.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import lombok.RequiredArgsConstructor;
import vn.datlich.service.EmailService;

import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequestMapping("/users")
@RequiredArgsConstructor
public class EmailController {
    private final EmailService emailService;

    @GetMapping("/send-email")
    @ResponseBody //để cho return "" ở cuối
    public String sendEmail() {
        String to = "mdat93972@gmail.com";
        String subject = "Test gửi Email";
        String body = """
        Gửi người dùng,
        Đây là một email mẫu với mục đích kiểm thử chức năng

        Trân trọng,
        Quản trị hệ thống.
        """;

        emailService.sendEmail(to, subject, body);
        return "Emaill sent successfully!";
    }



}
