# WebCoffee

[![CI](https://github.com/Daijestic/WebCoffee/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/Daijestic/WebCoffee/actions/workflows/ci.yml)

Website quản lý và bán hàng cho quán cà phê, viết bằng Spring Boot và Thymeleaf. Đây là dự án học tập nhóm 2 người (tháng 3 – 5/2025), trong đó tôi phụ trách chính backend.

## Chức năng

**Khách hàng**
- Đăng ký, đăng nhập, sửa hồ sơ, đổi mật khẩu, đổi ảnh đại diện
- Xem thực đơn theo loại món, xem chi tiết và chọn size
- Giỏ hàng lưu trên server; đặt hàng, thanh toán khi nhận hàng; xem lịch sử đơn

**Quản trị viên**
- Món (giá theo size, ảnh), người dùng, nhân viên
- Đơn hàng: lọc, xem chi tiết, đổi trạng thái, xóa
- Kho: nguyên liệu, phiếu nhập, phiếu xuất (tự cập nhật tồn kho)
- Ca làm việc và lịch làm việc
- Báo cáo: doanh thu theo thời gian, theo loại món, món bán chạy

**Xử lý đặt hàng:** người mua, số lượng, giá và phí ship đều lấy từ server. Tạo đơn và xóa giỏ nằm trong một transaction, có khóa để hai yêu cầu đồng thời không tạo hai đơn. Đơn hàng lưu giá tại thời điểm đặt.

## Bảo mật

- Đăng nhập bằng form và session với Spring Security; mật khẩu băm bằng BCrypt.
- Phân quyền theo URL: `/admin`, `/products`, `/staff` chỉ cho `ADMIN`; `/thanhtoan`, `/user` và trang hồ sơ chỉ cho `USER`.
- Các lỗi đã phát hiện và sửa:
  - Người đăng ký tự gán được quyền `ADMIN` hoặc ghi đè khách hàng khác → dùng DTO đăng ký riêng, không nhận `id`, `roles`, điểm.
  - Có thể đặt hàng hoặc sửa hồ sơ của người khác bằng cách đổi `id` → luôn lấy người dùng từ phiên đăng nhập.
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
| Cơ sở dữ liệu | MySQL (Connector/J 8.3.0), Flyway 9.22.3 |
| Hỗ trợ | Lombok 1.18.38, ModelMapper 3.2.0, Maven |
| Kiểm thử | Spring Boot Test, Spring Security Test, H2 |
| Vận hành | Docker, Docker Compose, GitHub Actions |

## Cấu trúc thư mục

Mã nguồn nằm trong `src/main/java/com/javaweb`:

| Thư mục | Nội dung |
|---|---|
| `controller`, `api` | Controller trả trang HTML và REST API |
| `service`, `repository` | Xử lý nghiệp vụ và truy cập dữ liệu |
| `entity`, `dto`, `converter` | Bảng dữ liệu, dữ liệu vào/ra và chuyển đổi giữa hai bên |
| `config`, `custom`, `exception` | Cấu hình bảo mật, thông tin đăng nhập, xử lý lỗi |

Migration cơ sở dữ liệu nằm trong `src/main/resources/db/migration`. Giao diện nằm trong `src/main/resources/templates` và `static`; ảnh món nằm trong `uploads`.

## Cách chạy

### Bằng Docker

Cần có Docker với Docker Compose.

```bash
cp .env.example .env
```

Điền `DB_PASSWORD`, `JWT_SIGNER_KEY` trong `.env`, và `ADMIN_PASSWORD` nếu cần vào trang quản trị (ý nghĩa ở [bảng bên dưới](#không-dùng-docker)). Sau đó:

```bash
docker compose up --build
```

Mở <http://localhost:8081>. Dữ liệu được giữ lại khi chạy `docker compose down`.

### Không dùng Docker

Cần có JDK 23, Maven và MySQL 8. Các lệnh dưới đây dùng cho Bash (trên Windows dùng Git Bash).

**1. Tạo cơ sở dữ liệu.** Flyway tự tạo các bảng khi ứng dụng khởi động.

```bash
mysql -u root -p -e "CREATE DATABASE webcoffee CHARACTER SET utf8mb4;"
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
| `DB_URL`, `DB_USERNAME` | Không | Mặc định là `webcoffee` trên `localhost:3306` và `root` |
| `ADMIN_PASSWORD` | Không | Có giá trị thì tạo tài khoản `admin` |
| `DEMO_USER_PASSWORD` | Không | Có giá trị thì tạo tài khoản `user` |
| `DEMO_DATA` | Không | `true` thì thêm thực đơn mẫu khi cơ sở dữ liệu chưa có món |

```bash
export DB_PASSWORD='<mật khẩu MySQL>'
export JWT_SIGNER_KEY="$(openssl rand -base64 64 | tr -d '\n')"
export ADMIN_PASSWORD='<tự chọn>'
export DEMO_USER_PASSWORD='<tự chọn>'
export DEMO_DATA=true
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

Test dùng H2 trong bộ nhớ, không cần MySQL hay biến môi trường. GitHub Actions chạy test ở mỗi lần push, đồng thời dựng ứng dụng bằng Docker Compose để kiểm tra migration trên MySQL thật. Hiện có 18 test tích hợp:

- `SecurityTest` (11): đăng ký, phân quyền, CSRF, mật khẩu, hồ sơ, upload.
- `OrderTest` (7): giá và giỏ hàng lấy từ server, đặt hàng đồng thời, giữ giá cũ, lọc đơn, báo cáo.

Chưa có test cho kho, ca làm việc và lịch làm việc.

## Giới hạn hiện tại

- **Thanh toán:** chỉ có thanh toán khi nhận hàng, chưa có thanh toán online và mã giảm giá.
- **Kho:** chưa tự trừ nguyên liệu khi bán hàng; chưa có trang thêm nhà cung cấp (dữ liệu mẫu có sẵn một).
- **Nhân viên:** có vai trò `STAFF` nhưng chưa có trang riêng; đặt món tại quán mới có trang xem món.
- **Điểm tích lũy:** có trường dữ liệu, chưa có cách cộng điểm.
- **JWT:** đã có mã tạo và kiểm tra token, nhưng chưa có endpoint cấp token dùng được.
- **Google/Facebook, Power BI:** đã có mã, mặc định tắt và chưa được kiểm thử.
