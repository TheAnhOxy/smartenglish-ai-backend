-- =====================================================================
-- Migration V6: Thêm cổng thanh toán SEPAY (VietQR), Quản lý Hóa đơn điện tử NĐ 123 và Đối soát SePay
-- =====================================================================

-- 1. Cập nhật CHECK constraint của cột gateway trong bảng payment.orders
ALTER TABLE payment.orders DROP CONSTRAINT IF EXISTS orders_gateway_check;
ALTER TABLE payment.orders ADD CONSTRAINT orders_gateway_check 
    CHECK (gateway IN ('VNPAY','MOMO','STRIPE','ZALOPAY','BANK_TRANSFER','ADMIN_GRANT','SEPAY'));

-- 2. Bổ sung các cột phục vụ SePay VietQR và thông tin khách hàng trên đơn hàng
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS order_code VARCHAR(50);
CREATE UNIQUE INDEX IF NOT EXISTS idx_payment_orders_order_code ON payment.orders(order_code);

ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS qr_url TEXT;
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ DEFAULT (now() + INTERVAL '48 hours');

-- Bổ sung thông tin người mua hàng / học viên phục vụ xuất hóa đơn và lập đơn tại quầy
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS customer_name VARCHAR(150);
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS customer_email VARCHAR(150);
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS customer_phone VARCHAR(30);
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS customer_address TEXT;
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS customer_tax_code VARCHAR(30);
ALTER TABLE payment.orders ADD COLUMN IF NOT EXISTS course_name VARCHAR(255);

CREATE INDEX IF NOT EXISTS idx_payment_orders_created_status ON payment.orders(created_at DESC, status);

-- 3. Tạo bảng lưu trữ Hóa đơn điện tử chuẩn Nghị định 123/2020/NĐ-CP & Thông tư 78/2021/TT-BTC
CREATE TABLE IF NOT EXISTS payment.invoices (
    id                      BIGSERIAL PRIMARY KEY,
    order_id                BIGINT NOT NULL REFERENCES payment.orders(id) ON DELETE CASCADE,
    invoice_number          VARCHAR(50) NOT NULL UNIQUE,       -- Ví dụ: #5, INV-202610-00005
    invoice_serial          VARCHAR(20) NOT NULL DEFAULT 'C26TIS', -- Ký hiệu C26TIS theo NĐ 123
    template_code           VARCHAR(20) NOT NULL DEFAULT '2',      -- Mẫu số 2: Hóa đơn bán hàng
    cqt_auth_code           VARCHAR(50),                           -- Mã xác thực của Cơ quan Thuế (34 ký tự hash)
    cqt_status              VARCHAR(30) DEFAULT 'ISSUED',          -- ISSUED (Đã phát hành), PENDING_CQT, FAILED
    status                  VARCHAR(20) DEFAULT 'PAID',            -- Trạng thái thanh toán hóa đơn
    tax_rate_type           VARCHAR(20) DEFAULT 'KCT',             -- KCT (Không chịu thuế GTGT cho Giáo dục)
    tax_amount              DECIMAL(12,2) DEFAULT 0,
    amount_before_tax       DECIMAL(12,2) NOT NULL,
    amount_final            DECIMAL(12,2) NOT NULL,
    amount_in_words         TEXT,                                  -- Số tiền bằng chữ
    seller_name             VARCHAR(255) DEFAULT 'HỘ KINH DOANH TIẾNG ANH SMARTENGLISH AI',
    seller_tax_code         VARCHAR(30) DEFAULT '066300009569',
    seller_address          TEXT DEFAULT '56/1 Đường số 5, Phường Linh Trung, Thành phố Thủ Đức, TP. Hồ Chí Minh',
    customer_name           VARCHAR(150) NOT NULL,
    customer_email          VARCHAR(150),
    customer_phone          VARCHAR(30),
    customer_address        TEXT,
    customer_tax_code       VARCHAR(30),                           -- Mã số thuế khách hàng (nếu là doanh nghiệp B2B)
    payment_method          VARCHAR(50) DEFAULT 'CK (VietQR Napas247)',
    pdf_url                 TEXT,                                  -- Link file PDF hóa đơn
    metadata                JSONB,                                 -- Dữ liệu kỹ thuật, chi tiết mặt hàng
    issued_at               TIMESTAMPTZ DEFAULT now(),
    created_at              TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_payment_invoices_order ON payment.invoices(order_id);
CREATE INDEX IF NOT EXISTS idx_payment_invoices_cqt_status ON payment.invoices(cqt_status);
CREATE INDEX IF NOT EXISTS idx_payment_invoices_created ON payment.invoices(created_at DESC);

-- 4. Tạo bảng lưu trữ Biến động số dư SePay (Sổ phụ Ngân hàng) để phục vụ Đối soát (Reconciliation)
CREATE TABLE IF NOT EXISTS payment.sepay_transactions (
    id                      BIGSERIAL PRIMARY KEY,
    sepay_id                BIGINT UNIQUE,                         -- ID giao dịch do SePay sinh ra
    bank_account            VARCHAR(50),                           -- Số tài khoản nhận
    bank_name               VARCHAR(50),                           -- Tên ngân hàng (MB, VCB, CTG, TCB, ACB...)
    amount_in               DECIMAL(12,2) NOT NULL,                -- Số tiền chuyển vào
    transaction_content     TEXT NOT NULL,                         -- Nội dung chuyển khoản gốc từ ngân hàng
    extracted_order_code    VARCHAR(50),                           -- Mã đơn hàng hệ thống bóc tách được (VD: SE10892)
    reference_code          VARCHAR(100),                          -- Mã tham chiếu ngân hàng (FT / Ref No)
    match_status            VARCHAR(30) DEFAULT 'MATCHED',         -- MATCHED, UNMATCHED, MANUAL_MATCHED, PARTIALLY_PAID
    order_id                BIGINT REFERENCES payment.orders(id) ON DELETE SET NULL,
    transaction_time        TIMESTAMPTZ NOT NULL,                  -- Thời gian xảy ra giao dịch tại ngân hàng
    created_at              TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_payment_sepay_tx_order_code ON payment.sepay_transactions(extracted_order_code);
CREATE INDEX IF NOT EXISTS idx_payment_sepay_tx_match_status ON payment.sepay_transactions(match_status);
CREATE INDEX IF NOT EXISTS idx_payment_sepay_tx_time ON payment.sepay_transactions(transaction_time DESC);
