# Deploy SmartEnglish lên AWS EC2

Luồng: `git push` (main / deploy/ec2) → GitHub Actions build 10 image → **GHCR** `ghcr.io/theanhoxy/smartenglish/<service>` → EC2 `./deploy.sh <sha>`.
Máy Windows không cần Docker, không build gì.

```
Internet ─► Caddy :80/:443 ─► api-gateway:8080 ─► (Eureka lb://) 8 service + ai-practice
                                   Redis · Kafka (KRaft) · Eureka   — chỉ trong mạng Docker
Neon PostgreSQL · MongoDB Atlas · Gemini API · S3 (ap-southeast-1) · R2 — dịch vụ ngoài
```

| Thông số | Giá trị |
|---|---|
| Account / Region | `318986393220` / `ap-southeast-2` (Sydney) |
| EC2 | `i-0ebcf5d8b8e09853d` · m7i-flex.large · Ubuntu 24.04 · IP `3.106.241.73` (auto-assigned, đổi khi stop/start) |
| Security Group | `smartenglish-sg`: 22 (1 IP), 80, 443 ✅ |
| EC2 role | `AWSEC2RoleforDefaultAWSServiceAccess` — đã có `AmazonEC2ContainerRegistryPowerUser` → pull ECR được, **không cần sửa** |
| ECR | `318986393220.dkr.ecr.ap-southeast-2.amazonaws.com/smartenglish/<service>` × 10 ✅ |
| Image tag | `<git-sha>` (rollback) + `latest` |

> `AWS_REGION` trong `.env` là region của **S3 bucket** (`ap-southeast-1`), không liên quan region EC2/ECR — giữ nguyên.

## RAM dự kiến (EC2 8 GiB)

| Container | mem_limit | Thực tế ước tính |
|---|---|---|
| auth, payment, notification, social, teacher (Xmx200m) | 600m | ~330–420 MB |
| content, learning (Xmx256m) | 680m | ~400–480 MB |
| api-gateway (Xmx200m) | 600m | ~320 MB |
| discovery (Xmx128m) | 320m | ~220 MB |
| Kafka KRaft (heap 256m) | 640m | ~420 MB |
| ai-practice (1 worker) | 384m | ~150 MB |
| Redis / Caddy | 96m / 96m | ~30 / ~25 MB |
| **Tổng** | | **~4.5–5 GB** + OS ~0.6 GB · swap 4 GB dự phòng |

JVM: `-Xss512k -XX:MaxMetaspaceSize -XX:ReservedCodeCacheSize=48m -XX:MaxDirectMemorySize=64m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -XX:+ExitOnOutOfMemoryError` → OOM thì container tự restart thay vì treo.

---

## Bước 0 — Bảo mật

- [x] Đổi mật khẩu Neon (mật khẩu cũ từng nằm trong git history).
- [ ] Cập nhật `DB_PASSWORD` trong `.env` local (vẫn là mật khẩu cũ → local sẽ lỗi kết nối).
- [ ] MongoDB Atlas → Network Access → thêm `3.106.241.73/32`.
- [ ] Chuyển `C:\KLTn\smartenglish-key.pem` vào `$HOME\.ssh\`.
- [ ] (Khuyến nghị) Chặn container đọc credential của EC2 role (role có S3/DynamoDB/SNS/SQS FullAccess):
  ```bash
  aws ec2 modify-instance-metadata-options --region ap-southeast-2 \
    --instance-id i-0ebcf5d8b8e09853d --http-tokens required --http-put-response-hop-limit 1
  ```
  Host vẫn dùng IMDS bình thường (deploy.sh pull ECR); container trong bridge network thì không. Container không cần — content-service dùng key S3 riêng trong `.env`.
  IAM action cần: `ec2:ModifyInstanceMetadataOptions`.

> **Đang dùng GHCR** (SCP/IAM chặn tạo OIDC). EC2 pull bằng PAT `read:packages` lưu ở `~/.ghcr` (dòng 1 username, dòng 2 token, chmod 600). Bước 1–2 dưới đây chỉ cần nếu chuyển lại sang ECR.

## Bước 1 — AWS (chạy từ thư mục `smartenglish-ai-backend`)

```bash
export AWS_PAGER="" R=ap-southeast-2 ACCT=318986393220

# 1. Lifecycle policy (repo đã tồn tại → chỉ gắn policy)          IAM: ecr:PutLifecyclePolicy
for s in discovery-service api-gateway auth-service content-service learning-service \
         ai-practice-service payment-service notification-service teacher-service social-service; do
  aws ecr put-lifecycle-policy --region $R --repository-name smartenglish/$s \
      --lifecycle-policy-text file://deploy/iam/ecr-lifecycle.json --query repositoryName --output text
done

# 2. GitHub OIDC provider                                         IAM: iam:CreateOpenIDConnectProvider
aws iam create-open-id-connect-provider \
  --url https://token.actions.githubusercontent.com --client-id-list sts.amazonaws.com

# 3. Role cho GitHub Actions — chỉ repo TheAnhOxy/smartenglish-ai-backend, nhánh main + deploy/ec2,
#    chỉ push vào smartenglish/*                                  IAM: iam:CreateRole, iam:PutRolePolicy
aws iam create-role --role-name smartenglish-github-ecr-push \
  --assume-role-policy-document file://deploy/iam/github-oidc-trust.json --max-session-duration 3600
aws iam put-role-policy --role-name smartenglish-github-ecr-push \
  --policy-name ecr-push-smartenglish --policy-document file://deploy/iam/github-ecr-push-policy.json
```

**Lưu ý SCP:** tài khoản thuộc AWS Organization có SCP *explicit deny* `iam:ListOpenIDConnectProviders`.
Nếu bước 2 cũng bị SCP chặn → không thể dùng OIDC. Khi đó dùng phương án dự phòng **GHCR**
(GitHub Container Registry): Actions push bằng `GITHUB_TOKEN` (không có AWS key nào), EC2 pull bằng
GitHub PAT `read:packages` lưu trong EC2. Không dùng IAM user access key dài hạn trong GitHub.

## Bước 2 — GitHub

Repo → Settings → Secrets and variables → Actions → **Variables** (không phải Secrets — đây không phải bí mật):

| Name | Value |
|---|---|
| `AWS_REGION` | `ap-southeast-2` |
| `AWS_ROLE_ARN` | `arn:aws:iam::318986393220:role/smartenglish-github-ecr-push` |

Push nhánh `deploy/ec2` → tab **Actions** → chờ 10 job xanh (~10–15 phút lần đầu, ~3–5 phút các lần sau nhờ cache).

## Bước 3 — EC2 (một lần)

Từ Windows (PowerShell), trong thư mục `smartenglish-ai-backend`:
```powershell
$KEY="$HOME\.ssh\smartenglish-key.pem"; $EC2="ubuntu@3.106.241.73"
scp -i $KEY deploy\docker-compose.prod.yml deploy\Caddyfile deploy\ec2-setup.sh deploy\deploy.sh deploy\healthcheck.sh "${EC2}:/tmp/"
ssh -i $KEY $EC2 "sudo bash /tmp/ec2-setup.sh && sudo mv /tmp/docker-compose.prod.yml /tmp/Caddyfile /tmp/deploy.sh /tmp/healthcheck.sh /opt/smartenglish/ && sudo chown ubuntu:ubuntu /opt/smartenglish/* && chmod +x /opt/smartenglish/*.sh"
```

File `.env` cho EC2 (= `.env` local + mật khẩu Neon mới + biến trong `deploy/.env.prod.example`), tạo ngoài repo rồi copy:
```powershell
scp -i $KEY <đường-dẫn>\.env.ec2 "${EC2}:/opt/smartenglish/.env"
ssh -i $KEY $EC2 "chmod 600 /opt/smartenglish/.env"
# rồi xoá file .env.ec2 ở local
```

## Bước 4 — Deploy

```bash
ssh -i ~/.ssh/smartenglish-key.pem ubuntu@3.106.241.73
cd /opt/smartenglish
./deploy.sh <git-sha>      # tag lấy từ GitHub Actions summary
```
Lần đầu ~5–8 phút: Redis/Kafka/Eureka → auth, content, notification → payment, social, teacher, learning → gateway, Caddy.

## Bước 5 — Kiểm tra

```bash
./healthcheck.sh                     # 12 container healthy + Eureka + qua gateway + Caddy + RAM
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f --tail=100 learning-service
```
Từ Windows: `curl http://3.106.241.73/api/v1/ai-practice/health`
Eureka: `ssh -i $KEY -L 8761:localhost:8761 $EC2` → http://localhost:8761

Smoke test: đăng nhập → khoá học → chat AI → thanh toán test (SePay webhook cần URL public: `http://3.106.241.73/...`).

## Rollback

```bash
./deploy.sh --rollback        # về tag trước (.previous_tag)
./deploy.sh <git-sha-cũ>      # hoặc chỉ định (ECR giữ 5 bản gần nhất)
```
DB: Neon → Branches → Restore (point-in-time).

## Chi phí (ước tính, $100 credits)

| Hạng mục | Chạy 24/7 | Chỉ chạy ~8h/ngày |
|---|---|---|
| m7i-flex.large (Sydney, on-demand) | ~$80–90/tháng | ~$27–30/tháng |
| EBS gp3 40 GB | ~$4.8/tháng | ~$4.8/tháng |
| Public IPv4 | ~$3.6/tháng | ~$1.2/tháng |
| ECR (~3 GB) | ~$0.3/tháng | ~$0.3/tháng |

→ Chạy 24/7 sẽ tiêu hết $100 trong ~1 tháng. **Stop EC2 khi không demo** để dùng được 2 tháng.
Giá tham khảo — kiểm tra lại trên AWS Pricing Calculator / Billing.

Khi stop/start, IP public **thay đổi** → phải cập nhật MongoDB Atlas allowlist, frontend, SePay webhook, SSH.
Elastic IP giữ IP cố định (~$3.6/tháng, kể cả khi instance stop) — chỉ tạo nếu bạn đồng ý.

## Vận hành

- Dọn đĩa: `docker system prune -af`.
- Đổi 1 service: push code → Actions build → `./deploy.sh <sha>`.
- Start lại EC2: container tự chạy (`restart: unless-stopped`); kiểm tra `./healthcheck.sh`.

## HTTPS / tên miền

Đang dùng: **https://3-106-241-73.sslip.io** (sslip.io tự trỏ về IP, miễn phí; Caddy tự lấy chứng chỉ Let's Encrypt và tự gia hạn).
`http://3.106.241.73` vẫn chạy song song (HTTP thuần qua IP).

Trong `/opt/smartenglish/.env`:
```
DOMAIN=3-106-241-73.sslip.io
CORS_ALLOWED_ORIGINS=...,https://3-106-241-73.sslip.io
```
Áp dụng: `docker compose -f docker-compose.prod.yml --env-file .env up -d caddy social-service`

**Khi IP đổi** (stop/start không có Elastic IP): đổi `DOMAIN=<a-b-c-d>.sslip.io` theo IP mới rồi chạy lại lệnh trên.

**Khi có tên miền thật** (vd `api.smartenglish.vn`):
1. Ở nhà cung cấp DNS tạo bản ghi `A  api  →  <IP EC2>` (nên dùng Elastic IP để không phải sửa lại).
2. Chờ `nslookup api.smartenglish.vn` trả đúng IP.
3. Sửa `.env`: `DOMAIN=api.smartenglish.vn` và thêm `https://<domain frontend>` vào `CORS_ALLOWED_ORIGINS`.
4. Chạy lệnh áp dụng ở trên → Caddy tự cấp chứng chỉ mới trong ~30 giây.
