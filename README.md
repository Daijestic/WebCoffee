# WebCoffee

[![CI](https://github.com/Daijestic/WebCoffee/actions/workflows/ci.yml/badge.svg?branch=master)](https://github.com/Daijestic/WebCoffee/actions/workflows/ci.yml)

Website quản lý và bán hàng cho quán cà phê, viết bằng Spring Boot, có giao diện Thymeleaf và REST API. Đây là dự án học tập nhóm 2 người (tháng 3 – 5/2025), trong đó tôi phụ trách chính backend.

## Chức năng

**Khách hàng**
- Đăng ký, đăng nhập, sửa hồ sơ, đổi mật khẩu, đổi ảnh đại diện
- Xem thực đơn theo loại món, xem chi tiết và chọn size
- Giỏ hàng lưu trên server; đặt hàng, thanh toán khi nhận hàng hoặc qua VNPAY; xem lịch sử đơn

**Quản trị viên**
- Món (giá theo size, ảnh), người dùng, nhân viên
- Đơn hàng: lọc, xem chi tiết, đổi trạng thái theo luồng xử lý
- Kho: nguyên liệu, phiếu nhập, phiếu xuất; tự trừ nguyên liệu theo công thức khi xác nhận đơn
- Ca làm việc và lịch làm việc
- Báo cáo: doanh thu theo thời gian, theo loại món, món bán chạy

## Điểm chính về backend

- **Đặt hàng:** người mua, số lượng, giá và phí ship đều lấy từ server. Tạo đơn và xóa giỏ nằm trong một transaction, có khóa để hai yêu cầu đồng thời không tạo hai đơn.
- **Tồn kho:** trừ bằng một câu `UPDATE` có điều kiện còn đủ hàng, nên nhiều đơn xác nhận cùng lúc không làm kho bị âm. Thiếu một nguyên liệu thì cả đơn được hoàn lại.
- **Thanh toán VNPAY:** kiểm tra chữ ký HMAC-SHA512 và số tiền; thông báo gửi lặp lại không ghi nhận hai lần.
- **JWT:** access token 15 phút, refresh token 7 ngày và chỉ dùng một lần. Cơ sở dữ liệu chỉ lưu mã băm; dùng lại token cũ sẽ thu hồi cả phiên.
- **Hiệu năng:** chuyển thống kê từ Java sang SQL, bỏ truy vấn N+1 và thêm index. Đo trên máy thử với MySQL 8 và 50.000 đơn:

| Trang | Trước | Sau |
|---|---|---|
| Tổng quan 30 ngày | 4,9 giây, 11.589 câu SQL | 47 ms, 4 câu |
| Doanh thu 12 tháng | 13,1 giây, 51.951 câu | 101 ms, 1 câu |
| Món bán chạy 12 tháng | 17,0 giây, 51.951 câu | 234 ms, 1 câu |
| Danh sách đơn hàng | 181 ms, 72 câu | 49 ms, 5 câu |
| Danh sách người dùng | 188 ms, 290 câu | 22 ms, 2 câu |

## REST API

Các endpoint nằm dưới `/api/v1`, dùng JWT trong header `Authorization: Bearer`. Tài liệu Swagger ở <http://localhost:8081/swagger-ui.html>.

| Nhóm | Endpoint | Quyền |
|---|---|---|
| Thực đơn | `GET /products`, `GET /products/{id}` | Không cần đăng nhập |
| Tài khoản | `POST /auth/register`, `/login`, `/refresh`, `/logout` | Không cần đăng nhập |
| Giỏ hàng | `GET /cart`, `POST /cart/items`, `PATCH` và `DELETE /cart/items/{productId}/{sizeId}` | `USER` |
| Đơn hàng | `POST /orders`, `GET /orders`, `GET /orders/{id}`, `POST /orders/{id}/payment-link` | `USER` |
| Quản trị | `GET /admin/orders`, `PATCH /admin/orders/{id}/status`, `GET` và `PUT /admin/products/{productId}/sizes/{sizeId}/recipe` | `ADMIN` |

## Bảo mật

- Trang web đăng nhập bằng form và session, REST API dùng JWT; mật khẩu băm bằng BCrypt.
- Phân quyền theo URL: `/admin`, `/products`, `/staff` chỉ cho `ADMIN`; `/thanhtoan`, `/user` và trang hồ sơ chỉ cho `USER`.
- Các lỗi đã phát hiện và sửa:
  - Người đăng ký tự gán được quyền `ADMIN` hoặc ghi đè khách hàng khác → dùng DTO đăng ký riêng, không nhận `id`, `roles`, điểm.
  - Có thể đặt hàng hoặc sửa hồ sơ của người khác bằng cách đổi `id` → luôn lấy người dùng từ phiên đăng nhập.
  - `/staff` bị công khai do sai thứ tự rule → đặt rule hạn chế lên trước.
  - Xóa món qua API không cần quyền `ADMIN` → đã giới hạn.
  - Bỏ trống mật khẩu khi sửa người dùng sẽ lưu mật khẩu rỗng → giữ mật khẩu cũ.
  - Upload dùng tên file của client → đặt tên bằng UUID, chỉ nhận đuôi file ảnh.
  - Tên khách hàng được chèn thẳng vào trang quản trị (XSS) → escape trước khi hiển thị.
  - Mật khẩu và khóa JWT nằm trong mã nguồn → chuyển sang biến môi trường.

## Công nghệ

| Nhóm | Sử dụng |
|---|---|
| Nền tảng | Java 23, Spring Boot 3.2.4 (Web, Data JPA, Security, Validation) |
| Giao diện | Thymeleaf, HTML, CSS, JavaScript |
| Cơ sở dữ liệu | MySQL (Connector/J 8.3.0), Flyway 9.22.3 |
| Hỗ trợ | Lombok 1.18.38, ModelMapper 3.2.0, springdoc-openapi 2.5.0, Maven |
| Kiểm thử | Spring Boot Test, Spring Security Test, H2 |
| Vận hành | Docker, Docker Compose, Caddy, GitHub Actions |

## Cấu trúc thư mục

Mã nguồn nằm trong `src/main/java/com/javaweb`:

| Thư mục | Nội dung |
|---|---|
| `controller` | Controller cho trang web |
| `api/v1` | REST API |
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
| `DEMO_DATA` | Không | `true` thì thêm thực đơn, công thức và kho mẫu khi cơ sở dữ liệu chưa có món |
| `VNPAY_TMN_CODE`, `VNPAY_HASH_SECRET` | Không | Tài khoản VNPAY sandbox; để trống thì tắt thanh toán online |
| `VNPAY_RETURN_URL` | Không | Địa chỉ VNPAY đưa khách quay về, mặc định `http://localhost:8081/vnpay-return` |
| `SWAGGER_ENABLED` | Không | `false` thì tắt trang Swagger |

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

### Triển khai lên máy chủ

Cần máy chủ có Docker và một tên miền trỏ về máy chủ đó. Điền thêm `DOMAIN` trong `.env`, đặt `DEMO_USER_PASSWORD` trống, rồi chạy:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up --build -d
```

Caddy tự xin chứng chỉ HTTPS và là dịch vụ duy nhất mở cổng ra ngoài; Swagger mặc định tắt. Để nhận thông báo thanh toán, khai báo với VNPAY địa chỉ IPN `https://<tên miền>/api/v1/payments/vnpay/ipn`.

## Chạy test

```bash
mvn test
```

Test dùng H2 trong bộ nhớ, không cần MySQL hay biến môi trường. GitHub Actions chạy test ở mỗi lần push, sau đó dựng ứng dụng bằng Docker Compose và đi hết luồng đặt hàng qua REST API trên MySQL thật. Hiện có 41 test tích hợp:

- `SecurityTest` (11): đăng ký, phân quyền, CSRF, mật khẩu, hồ sơ, upload.
- `OrderTest` (7): giá và giỏ hàng lấy từ server, đặt hàng đồng thời, giữ giá cũ, lọc đơn, báo cáo.
- `ApiTest` (14): JWT, refresh token, định dạng lỗi, giỏ hàng, quyền xem đơn, số câu truy vấn.
- `OrderFlowTest` (9): luồng trạng thái, trừ và hoàn kho, xác nhận đồng thời, phiếu nhập/xuất, VNPAY.

Chưa có test cho ca làm việc và lịch làm việc.

## Giới hạn hiện tại

- **VNPAY:** đã kiểm tra bằng dữ liệu tự ký theo tài liệu, chưa chạy với tài khoản sandbox thật. Hoàn tiền phải làm thủ công.
- **Công thức:** mới sửa được qua REST API, chưa có trang quản trị. Món chưa có công thức thì không trừ kho.
- **Kho:** chưa có trang thêm nhà cung cấp (dữ liệu mẫu có sẵn một); xóa phiếu nhập/xuất không đổi tồn kho.
- **Nhân viên:** có vai trò `STAFF` nhưng chưa có trang riêng; đặt món tại quán mới có trang xem món.
- **Điểm tích lũy, mã giảm giá:** có trường dữ liệu, chưa có cách dùng.
- **Google/Facebook, Power BI:** đã có mã, mặc định tắt và chưa được kiểm thử.
