package vn.datlich.web;

import org.springframework.stereotype.Component;
import vn.datlich.entity.BookingStatus;

import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component("fmt")
public class ViewFormat {

    private static final Locale VI = Locale.forLanguageTag("vi-VN");
    private static final DateTimeFormatter DMY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DM = DateTimeFormatter.ofPattern("dd/MM");
    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    public String vnd(Long amount) {
        if (amount == null) return "0₫";
        NumberFormat nf = NumberFormat.getIntegerInstance(VI);
        return nf.format(amount) + "₫";
    }

    public String duration(Integer minutes) {
        if (minutes == null) return "";
        if (minutes < 60) return minutes + " phút";
        int h = minutes / 60;
        int m = minutes % 60;
        return m == 0 ? h + " giờ" : h + " giờ " + m + " phút";
    }

    public String date(LocalDate date) {
        return date == null ? "" : date.format(DMY);
    }

    public String shortDate(LocalDate date) {
        return date == null ? "" : date.format(DM);
    }

    public String instantDate(Instant instant) {
        if (instant == null) return "";
        return instant.atZone(VN_ZONE).toLocalDate().format(DMY);
    }

    public String time(LocalTime time) {
        return time == null ? "" : time.format(HM);
    }

    public String dayName(int isoDay) {
        return switch (isoDay) {
            case 1 -> "Thứ 2";
            case 2 -> "Thứ 3";
            case 3 -> "Thứ 4";
            case 4 -> "Thứ 5";
            case 5 -> "Thứ 6";
            case 6 -> "Thứ 7";
            case 7 -> "Chủ nhật";
            default -> "";
        };
    }

    public String weekdayDate(LocalDate date) {
        if (date == null) return "";
        return dayName(date.getDayOfWeek().getValue()) + ", " + date.format(DMY);
    }

    public String statusLabel(BookingStatus status) {
        if (status == null) return "";
        return switch (status) {
            case PENDING -> "Chờ xác nhận";
            case CONFIRMED -> "Đã xác nhận";
            case COMPLETED -> "Hoàn thành";
            case REJECTED -> "Đã từ chối";
            case CANCELLED -> "Đã hủy";
        };
    }

    public String statusClass(BookingStatus status) {
        if (status == null) return "badge";
        return switch (status) {
            case PENDING -> "badge badge-pending";
            case CONFIRMED -> "badge badge-confirmed";
            case COMPLETED -> "badge badge-completed";
            case REJECTED -> "badge badge-rejected";
            case CANCELLED -> "badge badge-cancelled";
        };
    }
}
