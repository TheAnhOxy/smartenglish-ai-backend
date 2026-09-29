# SmartEnglish AI — Backend Microservices

[![Java](https://img.shields.io/badge/Java-17-ED8B00.svg?style=flat-square&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.5-6DB33F.svg?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2023.0-6DB33F.svg?style=flat-square&logo=spring&logoColor=white)](https://spring.io/projects/spring-cloud)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16%20(Neon)-4169E1.svg?style=flat-square&logo=postgresql&logoColor=white)](https://neon.tech)
[![MongoDB](https://img.shields.io/badge/MongoDB-Atlas-47A248.svg?style=flat-square&logo=mongodb&logoColor=white)](https://www.mongodb.com/atlas)
[![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-7.5-231F20.svg?style=flat-square&logo=apachekafka&logoColor=white)](https://kafka.apache.org/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D.svg?style=flat-square&logo=redis&logoColor=white)](https://redis.io/)
[![Docker](https://img.shields.io/badge/Docker-Compose-2496ED.svg?style=flat-square&logo=docker&logoColor=white)](https://www.docker.com/)

Repository chứa toàn bộ mã nguồn **Backend** của đồ án tốt nghiệp *Hệ thống học tập tiếng Anh thông minh tích hợp trí tuệ nhân tạo (SmartEnglish AI)*.

Hệ thống được thiết kế theo kiến trúc **Microservices** trên nền tảng **Spring Boot 3 (Java 17)**, kết hợp cơ sở dữ liệu phân tán đám mây (**PostgreSQL trên Neon** & **MongoDB Atlas**), bộ đệm **Redis**, và hàng đợi thông điệp **Apache Kafka**.

---

## 1. Kiến trúc tổng thể hệ thống

```
                           ┌────────────────────────┐
                           │   Client Applications  │
                           │ (Admin Web / Learner / │
                           │      Mobile App)       │
                           └───────────┬────────────┘
                                       │ HTTP / REST
                                       ▼
                     ┌───────────────────────────────────┐
                     │    API Gateway (Spring Cloud)     │
                     │    Port: 8080 (Redis RateLimit)   │
                     └─────────────────┬─────────────────┘
                                       │
         ┌──────────────┬──────────────┼──────────────┬──────────────┐
         ▼              ▼              ▼              ▼              ▼
  ┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐┌─────────────┐
  │auth-service ││content-     ││learning-    ││ai-practice- ││payment-     │
  │  Port 8081  ││service      ││service      ││service      ││service      │
  │ (JWT/Users) ││  Port 8082  ││  Port 8083  ││  Port 8084  ││  Port 8085  │
  │Schema: auth ││Schema:content││Schema:learn ││MongoDB+PG   ││Schema:payment│
  └──────┬──────┘└──────┬──────┘└──────┬──────┘└──────┬──────┘└──────┬──────┘
         │              │              │              │              │
         ├──────────────┼──────────────┼──────────────┴──────────────┘
         ▼              ▼              ▼
  ┌─────────────┐┌─────────────┐┌─────────────┐
  │notification-││teacher-     ││social-      │
  │service      ││service      ││service      │
  │  Port 8086  ││  Port 8087  ││  Port 8088  │
  │Schema: notif││Schema:teach ││Schema:social│
  └──────┬──────┘└──────┬──────┘└──────┬──────┘
         │              │              │
         └──────────────┴──────────────┘
                        │
         ┌──────────────┴──────────────┐
         │     Kafka Event Bus (9092)   │
         │     Redis 7 Cache (6379)    │
         └─────────────────────────────┘
```

---

## 2. Danh sách Microservices & Cơ sở dữ liệu

Mỗi service quản lý một miền nghiệp vụ riêng biệt, hoạt động độc lập và sử dụng schema riêng trên **Cloud PostgreSQL (Neon)** hoặc **MongoDB Atlas**:

| Service | Port | Database / Schema | Chức năng chính |
|---|---|---|---|
| **`api-gateway`** | `8080` | Redis 7 | Điểm đón request duy nhất, định tuyến động, kiểm tra bảo mật, rate-limiting |
| **`auth-service`** | `8081` | Neon PG: `auth` | Đăng ký, đăng nhập, JWT (Access/Refresh), phân quyền RBAC, quản lý profile |
| **`content-service`** | `8082` | Neon PG: `content` | Kho từ vựng, phiên âm IPA, chủ đề, cấu trúc câu, khóa học, bài học |
| **`learning-service`** | `8083` | Neon PG: `learning` | Tiến trình học tập, ngân hàng câu hỏi, bài quiz/test, thuật toán ôn tập ngắt quãng (SRS Flashcard) |
| **`ai-practice-service`** | `8084` | MongoDB Atlas & PG: `ai_practice` | Chấm phát âm (Phoneme level), sửa lỗi bài viết/essay AI, chatbot luyện giao tiếp, tích hợp Google Gemini AI |
| **`payment-service`** | `8085` | Neon PG: `payment` | Quản lý gói cước Premium, mã giảm giá, xử lý đơn hàng & tích hợp cổng thanh toán (VNPay, MoMo, Stripe) |
| **`notification-service`** | `8086` | Neon PG: `notification` | Mẫu thông báo, gửi email kích hoạt/nhắc học, push notifications thời gian thực (Kafka consumer) |
| **`teacher-service`** | `8087` | Neon PG: `teacher` | Quản lý lớp học, phân công bài tập, chấm điểm và thống kê tiến độ học viên của giáo viên |
| **`social-service`** | `8088` | Neon PG: `social` | Diễn đàn học tập, bài viết cộng đồng, bình luận, tương tác và bảng xếp hạng thành tích |

---

## 3. Công nghệ sử dụng

- **Ngôn ngữ & Nền tảng**: Java 17, Spring Boot 3.2.5
- **Kiến trúc**: Microservices, Event-Driven Architecture (Kafka), RESTful API
- **Data Access & Migration**: Spring Data JPA, Hibernate 6, Flyway Migration
- **Cơ sở dữ liệu**:
  - **Cloud PostgreSQL (Neon)**: Lưu trữ dữ liệu quan hệ, phân tách schema cho từng service
  - **MongoDB Atlas**: Lưu trữ phân tích bài nộp AI không có cấu trúc cố định và lịch sử hội thoại
- **Cache & Message Broker**: Redis 7, Apache Kafka & Zookeeper
- **Tài liệu API**: SpringDoc OpenAPI 3, Swagger UI
- **Container**: Docker & Docker Compose

---

## 4. Cấu trúc thư mục repository

```
smartenglish-ai-backend/
├── api-gateway/            # Cổng giao tiếp API tập trung (Spring Cloud Gateway)
├── auth-service/           # Dịch vụ xác thực & phân quyền
├── content-service/        # Dịch vụ quản lý học liệu & từ vựng
├── learning-service/       # Dịch vụ tiến trình học tập & kiểm tra
├── ai-practice-service/    # Dịch vụ luyện phát âm & viết bằng AI (MongoDB + PG)
├── payment-service/        # Dịch vụ thanh toán & đăng ký gói
├── notification-service/   # Dịch vụ gửi thông báo & email
├── teacher-service/        # Dịch vụ quản lý giảng dạy cho giáo viên
├── social-service/         # Dịch vụ mạng xã hội & cộng đồng học tập
├── docker-compose.yml      # Orchestration cho toàn bộ hạ tầng & microservices
├── pom.xml                 # Root Maven POM quản lý dependency tập trung
└── README.md
```

---

## 5. Hướng dẫn cài đặt & Khởi chạy

### 5.1. Yêu cầu môi trường
- **JDK**: Java 17 trở lên
- **Maven**: Phiên bản 3.8+
- **Docker & Docker Compose**: (Nếu muốn chạy hạ tầng cục bộ Redis, Kafka)
- **Kết nối Internet**: Để kết nối tới cơ sở dữ liệu đám mây Neon PostgreSQL và MongoDB Atlas

### 5.2. Chạy một Service độc lập (Ví dụ: `content-service` để test với Frontend Admin)
Khi phát triển tính năng đơn lẻ (như Quản lý Từ vựng), bạn có thể chạy trực tiếp service đó mà không cần bật toàn bộ hệ thống:

```powershell
# Chuyển vào thư mục service
cd content-service

# Biên dịch mã nguồn
mvn clean compile

# Chạy Spring Boot application
mvn spring-boot:run
```

- Service sẽ tự động kết nối Neon PostgreSQL, chạy Flyway migration để cập nhật schema và nạp dữ liệu mẫu ban đầu.
- Truy cập Swagger UI để kiểm tra API: [http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html)

### 5.3. Chạy toàn bộ hệ thống bằng Docker Compose
Để khởi động toàn bộ cụm hạ tầng (Kafka, Zookeeper, Redis) cùng tất cả Microservices:

```powershell
# Tại thư mục gốc smartenglish-ai-backend
docker-compose up -d --build
```

Kiểm tra trạng thái các container:
```powershell
docker-compose ps
```

---

## 6. Tài liệu API & Kiểm thử

Mỗi service khi chạy đều tích hợp sẵn Swagger UI độc lập:

- **Gateway**: `http://localhost:8080`
- **Auth Service**: `http://localhost:8081/swagger-ui/index.html`
- **Content Service**: `http://localhost:8082/swagger-ui/index.html`
- **Learning Service**: `http://localhost:8083/swagger-ui/index.html`
- **AI Practice Service**: `http://localhost:8084/swagger-ui/index.html`
- **Payment Service**: `http://localhost:8085/swagger-ui/index.html`
- **Notification Service**: `http://localhost:8086/swagger-ui/index.html`
- **Teacher Service**: `http://localhost:8087/swagger-ui/index.html`
- **Social Service**: `http://localhost:8088/swagger-ui/index.html`

---

## 7. Tài khoản kiểm thử mẫu (Test Accounts)

Liên hệ TheAnhOXY để được cấp tài khoản thử nghiệm

---

## 8. Thành viên thực hiện

- **Nguyễn Thế Anh** — Sinh viên thực hiện
- **Nguyễn Tuấn Anh** — Sinh viên thực hiện

