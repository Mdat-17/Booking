# ĐặtLịch — MVP SaaS Đặt lịch cho Salon, Spa & Tiệm Nail

Ứng dụng web đặt lịch hẹn đa cửa hàng (multi-tenant) cho salon tóc, spa và tiệm nail tại Việt Nam.

## Công nghệ
- **Backend & Frontend**: Spring Boot 3.4, **Java 21**, **Thymeleaf**, Spring Security (JWT `HttpOnly` cookie + Bearer header), REST API `/api/**`.
- **Database**: PostgreSQL 16, Spring Data JPA, **Liquibase** (`db.changelog-master.yaml`).
- **Triển khai**: Docker & Docker Compose.

## Mở & sửa code trong VS Code
```powershell
code C:\Users\minhd\.gemini\antigravity\scratch\salon-booking\salon-booking.code-workspace
```
Thư mục giao diện Thymeleaf: `backend/src/main/resources/templates/`
File CSS: `backend/src/main/resources/static/css/app.css`
File Liquibase migration: `backend/src/main/resources/db/changelog/`

## Chạy bằng Docker Compose
Nếu trước đó bạn từng chạy bản Flyway, hãy xóa volume DB cũ 1 lần để Liquibase tạo schema mới:
```powershell
docker compose down -v
docker compose up --build
```
Lần sau chỉ cần:
```powershell
docker compose up --build
```

Mở trình duyệt:
- Trang chủ: http://localhost:8080
- Đăng ký chủ tiệm: http://localhost:8080/register
- Đăng nhập (chủ tiệm & admin): http://localhost:8080/login
- Bảng điều khiển chủ tiệm: http://localhost:8080/dashboard
- Quản trị hệ thống (Super Admin): http://localhost:8080/admin
- Trang đặt lịch khách hàng: `http://localhost:8080/booking/{slug}`

## Tài khoản Super Admin
Cấu hình trong `.env` (`ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_FULL_NAME`). Backend tự động tạo tài khoản `ADMIN` khi khởi động nếu email chưa tồn tại.
