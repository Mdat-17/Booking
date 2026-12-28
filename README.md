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

## Deploy miễn phí bằng Render và Neon

1. Tạo PostgreSQL project trên [Neon](https://neon.tech/) và lấy host, database, username, password.
2. Trên [Render](https://render.com/), tạo **Web Service** từ repository GitHub này:
   - Runtime: **Docker**
   - Root Directory: `backend`
   - Dockerfile: `Dockerfile`
   - Instance Type: **Free**
3. Thêm các biến môi trường vào service Render:

   | Key | Value |
   | --- | --- |
   | `SPRING_DATASOURCE_URL` | `jdbc:postgresql://<neon-host>/<database>?sslmode=require` |
   | `SPRING_DATASOURCE_USERNAME` | Neon username |
   | `SPRING_DATASOURCE_PASSWORD` | Neon password |
   | `APP_JWT_SECRET` | Secret ngẫu nhiên dài ít nhất 32 ký tự |
   | `APP_PUBLIC_URL` | URL HTTPS Render cấp, ví dụ `https://ten-service.onrender.com` |
   | `APP_COOKIE_SECURE` | `true` |
   | `APP_EMAIL_ENABLED` | `false` |

   Render cung cấp biến `PORT` cho ứng dụng. Khi email bị tắt, đăng ký tài khoản vẫn hoạt động nhưng không gửi email chào mừng; Render Free chặn kết nối SMTP trên cổng 587. Hãy đặt `APP_EMAIL_ENABLED=false` để tránh gửi email qua cổng bị chặn.
4. Nhấn **Deploy**. Liquibase sẽ tạo/cập nhật schema trên Neon khi ứng dụng khởi động. Dùng URL Render để mở trang chủ và gửi link dạng `/booking/{slug}` cho khách.

Render Free có thể dừng service sau 15 phút không có truy cập; lượt truy cập tiếp theo có thể mất khoảng một phút để khởi động. Neon Free có giới hạn tài nguyên và tự scale về 0 khi không hoạt động. Đây phù hợp để thử nghiệm, không đảm bảo hoạt động liên tục như dịch vụ production.
