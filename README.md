<h1 align="center">SmartEnglish AI — Backend Microservices</h1>

<p align="center">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white" alt="Java 17" />
  <img src="https://img.shields.io/badge/Spring_Boot-3.2.5-6DB33F?style=flat-square&logo=springboot&logoColor=white" alt="Spring Boot" />
  <img src="https://img.shields.io/badge/Spring_Cloud-Gateway_%2B_Eureka-6DB33F?style=flat-square&logo=spring&logoColor=white" alt="Spring Cloud" />
  <img src="https://img.shields.io/badge/FastAPI-Python-009688?style=flat-square&logo=fastapi&logoColor=white" alt="FastAPI" />
  <img src="https://img.shields.io/badge/PostgreSQL-Flyway-4169E1?style=flat-square&logo=postgresql&logoColor=white" alt="PostgreSQL" />
  <img src="https://img.shields.io/badge/MongoDB-social-47A248?style=flat-square&logo=mongodb&logoColor=white" alt="MongoDB" />
  <img src="https://img.shields.io/badge/Kafka-events-231F20?style=flat-square&logo=apachekafka&logoColor=white" alt="Kafka" />
  <img src="https://img.shields.io/badge/Redis-cache-DC382D?style=flat-square&logo=redis&logoColor=white" alt="Redis" />
</p>

Backend của hệ thống học tiếng Anh SmartEnglish AI (*Loxera English*): 9 service Spring Boot + 1 service AI viết bằng FastAPI,
đứng sau một API Gateway. Phục vụ web quản lý ([`smartenglish-admin`](../smartenglish-admin)) và ứng dụng học viên ([`smartenglish-ai-mobile`](../smartenglish-ai-mobile)).

---

## 1. Kiến trúc

```
                 Web quản lý (React)        App học viên (Expo)
                          │                         │
                          └────────── HTTPS ────────┘
                                       ▼
                       API Gateway :8080  (JWT, CORS, phân quyền theo route)
                                       │  lb://<service>  ◄── Eureka discovery-service :8761
     ┌──────────────┬──────────────┬───┴──────────┬──────────────┬──────────────┐
     ▼              ▼              ▼              ▼              ▼              ▼
  auth :8081   content :8082  learning :8083  teacher :8087  payment :8085  social :8088
  người dùng,  từ vựng, đề,   bộ thẻ, SRS,    lớp, giao bài, gói, SePay,    bài đăng, chat
  JWT, OTP     AI soạn bài    lộ trình, XP    chấm điểm      hoàn tiền      (MongoDB, WS)
                                       │
                     ai-practice :8084 (FastAPI)  notification :8086
                     luyện nói, chấm phát âm      IN_APP / SSE / Push / Email
                                       │
                 PostgreSQL (schema riêng mỗi service) · MongoDB · Redis · Kafka
```

| Service | Cổng | Trách nhiệm | Lưu trữ |
|---|---|---|---|
| `api-gateway` | 8080 | Cửa vào duy nhất, kiểm tra JWT, route công khai / admin, WebSocket `/ws-chat` | — |
| `discovery-service` | 8761 | Eureka: service tự đăng ký, gateway gọi bằng `lb://` | — |
| `auth-service` | 8081 | Đăng ký, đăng nhập (email, Google), OTP, refresh token, vai trò & quyền, danh bạ người dùng | PostgreSQL `auth` |
| `content-service` | 8082 | Từ vựng, chủ đề, ngữ pháp, phát âm, bài đọc/nghe, đề thi, nội dung AI, chatbot gia sư | PostgreSQL `content` |
| `learning-service` | 8083 | Bộ thẻ, ôn tập SRS, lộ trình, quiz, kiểm tra trình độ, XP / streak / bảng xếp hạng | PostgreSQL `learning` |
| `ai-practice-service` | 8084 | FastAPI: luyện nói theo kịch bản, chấm phát âm, quét ảnh học từ | PostgreSQL |
| `payment-service` | 8085 | Gói dịch vụ, đơn hàng, webhook SePay (VietQR), huỷ gói & hoàn tiền | PostgreSQL `payment` |
| `notification-service` | 8086 | Thông báo đa kênh, hẹn giờ, thử lại, tuỳ chọn người dùng | PostgreSQL + Redis |
| `teacher-service` | 8087 | Lớp học, thành viên, bài tập, bài nộp, chấm điểm | PostgreSQL `teacher` |
| `social-service` | 8088 | Bài đăng, bạn bè, chat realtime (STOMP), trạng thái online, báo cáo vi phạm | MongoDB + Redis |

## 2. Công nghệ & lý do chọn

| Công nghệ | Dùng cho | Lý do |
|---|---|---|
| Spring Boot 3, Spring Cloud Gateway | Các service nghiệp vụ, cổng vào | Hệ sinh thái ổn định, bảo mật và kiểm thử đầy đủ |
| Eureka | Service discovery | Không ghi cứng địa chỉ container, dễ tăng số bản sao |
| FastAPI + Google GenAI | AI luyện nói, phát âm | Thư viện AI / xử lý âm thanh của Python tốt hơn |
| PostgreSQL + Flyway | Dữ liệu quan hệ | Mỗi service một schema; Flyway quản lý migration, Hibernate chỉ `validate` |
| MongoDB | Bài đăng, tin nhắn | Dữ liệu dạng tài liệu, ghi nhiều |
| Redis | Cache, trạng thái online, giới hạn tần suất | Nhanh, có TTL |
| Kafka | Sự kiện học tập → thông báo | Tách rời nghiệp vụ, không làm chậm service gốc |
| SePay | Thanh toán chuyển khoản VietQR | Phổ biến ở Việt Nam, phí thấp, có webhook |
| Gemini | Chatbot, soạn đề, bóc tách PDF, nhận xét phát âm | Một nhà cung cấp cho nhiều tác vụ, có quota theo vai trò |

Chi tiết các luồng (token, tìm kiếm, import từ vựng, thanh toán, IPA, chat, thông báo): xem [`QUESTION.md`](../QUESTION.md).

## 3. Cấu trúc repository

```
smartenglish-ai-backend/
├── api-gateway/            # Spring Cloud Gateway (application-dev.yml được mount vào container)
├── discovery-service/      # Eureka server
├── auth-service/  content-service/  learning-service/  teacher-service/
├── payment-service/  notification-service/  social-service/
├── ai-practice-service/    # FastAPI (agents/, routers/, services/)
├── docker-compose.yml      # Zookeeper, Kafka, Redis + toàn bộ service
├── .env.example            # Biến môi trường mẫu
└── pom.xml                 # Maven parent
```

Mỗi service Java: `controller/ → service/ → repository/ → entity/`, migration ở `src/main/resources/db/migration`.

## 4. Chạy cục bộ

### Yêu cầu

- Docker Desktop (khuyến nghị cấp **≥ 8 GB RAM** cho WSL2 — build nhiều service cùng lúc dễ làm Docker dừng khi thiếu RAM)
- JDK 17 + Maven 3.8+ (khi chạy service ngoài Docker)
- PostgreSQL (cloud hoặc local) và MongoDB (Atlas hoặc local)

### Các bước

```bash
cp .env.example .env          # điền DB, JWT secret, Gemini key, SePay, email…
mvn -pl payment-service -am -DskipTests package   # payment-service build Docker từ file JAR có sẵn
docker compose up -d --build
docker compose ps
```

- Khởi động `discovery-service` trước; gateway trả `503` cho tới khi service đích đã đăng ký vào Eureka (xem `http://localhost:8761`).
- Build lần lượt từng service (`docker compose build <service>`) nếu máy ít RAM.

### Swagger UI

`http://localhost:<cổng>/swagger-ui/index.html` với cổng ở bảng mục 1 (8081 – 8088).

## 5. Triển khai (EC2)

1. Cài Docker, sao chép `.env` thật lên máy chủ (không commit file này).
2. Đặt Nginx trước gateway, cấp HTTPS bằng Let's Encrypt, cho phép nâng cấp WebSocket ở `/ws-chat`.
3. Đổi URL webhook trong dashboard SePay từ địa chỉ ngrok sang `https://api.<domain>/api/v1/payment/webhook/sepay`.
4. Không public các cổng 8081 – 8088, 8761, 6379, 9092 ra Internet; chỉ mở 80/443.

## 6. Bảo mật đã áp dụng

- JWT access token 24 giờ + refresh token 30 ngày (thu hồi khi đăng xuất).
- Gateway chặn route `/admin/**` với người không phải quản trị; từng service kiểm tra lại quyền sở hữu.
- Webhook SePay xác thực bằng token và chống xử lý trùng sự kiện.
- Flyway `clean-disabled: true` — không bao giờ tự xoá dữ liệu khi migration lỗi.
- Không có giá trị mặc định cho secret nội bộ (`app.internal.secret` phải khai báo qua biến môi trường).

## 7. Tài khoản kiểm thử

Liên hệ nhóm thực hiện để được cấp tài khoản thử nghiệm.

## 8. Thành viên thực hiện

- **Nguyễn Thế Anh** — Sinh viên thực hiện
- **Nguyễn Tuấn Anh** — Sinh viên thực hiện
