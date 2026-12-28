# WebCoffee

Website quản lý và bán hàng cho quán cà phê, viết bằng Spring Boot và Thymeleaf. Đây là dự án học tập nhóm 2 người (tháng 3 – 5/2025), trong đó tôi phụ trách chính backend.

## Chức năng

**Khách hàng**
- Đăng ký, đăng nhập, đăng xuất, xem hồ sơ cá nhân
- Xem thực đơn theo loại món, xem chi tiết món
- Thêm món vào giỏ hàng (lưu trên trình duyệt)

**Quản trị viên**
- Món: xem, thêm, sửa, xóa, tải ảnh lên, tìm kiếm và lọc theo loại
- Người dùng: xem, thêm, sửa, xóa, tìm kiếm, gán quyền

> Đặt hàng và quản lý hóa đơn **chưa hoàn thành**, xem [Giới hạn hiện tại](#giới-hạn-hiện-tại).

## Bảo mật

- Đăng nhập bằng form và session với Spring Security; mật khẩu băm bằng BCrypt.
- Phân quyền theo URL: `/admin`, `/products`, `/staff` chỉ cho `ADMIN`; `/thanhtoan`, `/user` chỉ cho `USER`.
- Các lỗi đã phát hiện và sửa:
  - Người đăng ký tự gán được quyền `ADMIN` hoặc ghi đè khách hàng khác → dùng DTO đăng ký riêng, không nhận `id`, `roles`, điểm.
  - `/staff` bị công khai do sai thứ tự rule → đặt rule hạn chế lên trước.
  - Xóa món qua API không cần quyền `ADMIN` → đã giới hạn.
  - Bỏ trống mật khẩu khi sửa người dùng sẽ lưu mật khẩu rỗng → giữ mật khẩu cũ.
  - Upload dùng tên file của client → đặt tên bằng UUID, chỉ nhận đuôi file ảnh.
  - Mật khẩu và khóa JWT nằm trong mã nguồn → chuyển sang biến môi trường.

## Công nghệ

| Nhóm | Sử dụng |
|---|---|
| Nền tảng | Java 23, Spring Boot 3.2.4 (Web, Data JPA, Security, Validation) |
| Giao diện | Thymeleaf, HTML, CSS, JavaScript |
| Cơ sở dữ liệu | MySQL (Connector/J 8.3.0) |
| Hỗ trợ | Lombok 1.18.38, ModelMapper 3.2.0, Maven |
| Kiểm thử | Spring Boot Test, Spring Security Test, H2 |

## Cấu trúc thư mục

Mã nguồn nằm trong `src/main/java/com/javaweb`:

| Thư mục | Nội dung |
|---|---|
| `controller`, `api` | Controller trả trang HTML và REST API |
| `service`, `repository` | Xử lý nghiệp vụ và truy cập dữ liệu |
| `entity`, `dto`, `converter` | Bảng dữ liệu, dữ liệu vào/ra và chuyển đổi giữa hai bên |
| `config`, `custom`, `exception` | Cấu hình bảo mật, thông tin đăng nhập, xử lý lỗi |

Giao diện nằm trong `src/main/resources/templates` và `static`; ảnh món nằm trong `uploads`.

## Cách chạy

Cần có JDK 23, Maven và MySQL 8. Các lệnh dưới đây dùng cho Bash (trên Windows dùng Git Bash).

**1. Tạo cơ sở dữ liệu.** Các bảng được tự tạo khi ứng dụng khởi động.

```bash
mysql -u root -p -e "CREATE DATABASE webdemo CHARACTER SET utf8mb4;"
```

**2. Tạo tệp cấu hình từ tệp mẫu.**

```bash
cp src/main/resources/application.properties.example src/main/resources/application.properties
```

**3. Đặt biến môi trường.**

| Biến | Bắt buộc | Ý nghĩa |
|---|---|---|
| `DB_PASSWORD` | Có | Mật khẩu MySQL |
| `JWT_SIGNER_KEY` | Có | Khóa ký JWT, tối thiểu 64 byte |
| `DB_URL`, `DB_USERNAME` | Không | Mặc định là `webdemo` trên `localhost:3306` và `root` |
| `ADMIN_PASSWORD` | Không | Có giá trị thì tạo tài khoản `admin` |
| `DEMO_USER_PASSWORD` | Không | Có giá trị thì tạo tài khoản `user` |

```bash
export DB_PASSWORD='<mật khẩu MySQL>'
export JWT_SIGNER_KEY="$(openssl rand -base64 64 | tr -d '\n')"
export ADMIN_PASSWORD='<tự chọn>'
export DEMO_USER_PASSWORD='<tự chọn>'
```

Tài khoản `admin` và `user` **chỉ dùng để thử trên máy cá nhân**.

**4. Chạy ứng dụng.**

```bash
mvn spring-boot:run
```

Mở <http://localhost:8081>, đăng nhập tại <http://localhost:8081/login>. Tài khoản `admin` được chuyển đến trang quản trị `/admin/`.

Nếu dùng JDK 21, thêm `-Djava.version=21` vào lệnh `mvn`.

## Chạy test

```bash
mvn test
```

Test dùng H2 trong bộ nhớ, không cần MySQL hay biến môi trường. Hiện có 9 test tích hợp trong `SecurityTest`, tập trung vào bảo mật: đăng ký, phân quyền, CSRF, mật khẩu và upload. Chưa có test cho phần nghiệp vụ.

## Giới hạn hiện tại

- **Đặt hàng:** có giao diện thanh toán, entity và một phần service, nhưng chưa có controller nhận đơn; giỏ hàng chưa nối với trang thanh toán.
- **Quản trị:** các mục đơn hàng, danh mục, báo cáo và cài đặt mới có trên menu.
- **Dữ liệu mẫu:** chưa có. Trang khách hàng lọc món theo ID loại cố định trong mã, nên thực đơn trống trên cơ sở dữ liệu mới.
- **Kho, ca làm việc, nhà cung cấp:** mới có entity.
- **JWT:** đã có mã tạo và kiểm tra token, nhưng chưa có endpoint cấp token dùng được.
- **Google/Facebook:** đã có mã, mặc định tắt và chưa được kiểm thử.
