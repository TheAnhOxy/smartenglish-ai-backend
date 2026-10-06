-- =====================================================================
-- Migration V4: Seed Class Bundles & Real Orders/Subscriptions for KPI
-- Schema: payment
-- =====================================================================

-- 1. Class Bundles in subscription_plans
INSERT INTO payment.subscription_plans (
    id, target_type, name, badge, price_monthly, price_yearly, duration_months,
    max_classes, max_students, daily_ai_chat, daily_ai_speaking, weekly_ai_writing, daily_ai_scan,
    is_popular, is_active, sort_order, features
) VALUES
(
    'BUNDLE-20', 'BUNDLE', 'Gói Lớp Học Nhỏ (20 Học viên)', 'Giảm 30%', 2790000, 0, 6,
    1, 20, 9999, 9999, 9999, 9999,
    FALSE, TRUE, 1,
    '[
      {"key": "students", "label": "Bao gồm 20 tài khoản học viên đầy đủ quyền lợi", "enabled": true},
      {"key": "duration", "label": "Thời hạn sử dụng 6 tháng", "enabled": true},
      {"key": "ideal_for", "label": "Phù hợp lớp IELTS / TOEIC cấp tốc", "enabled": true}
    ]'::jsonb
),
(
    'BUNDLE-40', 'BUNDLE', 'Gói Lớp Học Tiêu Chuẩn (40 Học viên)', 'Giảm 45%', 4390000, 0, 6,
    2, 40, 9999, 9999, 9999, 9999,
    TRUE, TRUE, 2,
    '[
      {"key": "students", "label": "Bao gồm 40 tài khoản học viên", "enabled": true},
      {"key": "duration", "label": "Thời hạn sử dụng 6 tháng", "enabled": true},
      {"key": "ideal_for", "label": "Phù hợp lớp phổ thông & trung tâm", "enabled": true}
    ]'::jsonb
),
(
    'BUNDLE-100', 'BUNDLE', 'Gói Khối / Khóa Học (100 Học viên)', 'Giảm 55%', 8990000, 0, 6,
    5, 100, 9999, 9999, 9999, 9999,
    FALSE, TRUE, 3,
    '[
      {"key": "students", "label": "Bao gồm 100 tài khoản học viên", "enabled": true},
      {"key": "duration", "label": "Thời hạn sử dụng 6 tháng", "enabled": true},
      {"key": "ideal_for", "label": "Phù hợp trường học & khối liên kết", "enabled": true}
    ]'::jsonb
)
ON CONFLICT (id) DO NOTHING;

-- 2. Real Orders for current month and previous month revenue calculation
INSERT INTO payment.orders (
    id, user_id, amount_original, discount_amount, amount_final, gateway, gateway_txn_id,
    status, metadata, payment_url, invoice_number, ip_address, device_info, affiliate_code, idempotency_key, created_at
) VALUES
(2, 2, 2390000.00, 0, 2390000.00, 'VNPAY', 'VNP29381203', 'SUCCESS', '{"plan": "T-PLAN-PRO"}'::jsonb, 'https://vnpay.vn/pay/order2', 'INV-202610-002', '118.69.182.4', '{"os": "macOS"}'::jsonb, NULL, 'IDEMP_ORD_002', NOW() - INTERVAL '2 days'),
(3, 3, 1490000.00, 0, 1490000.00, 'MOMO', 'MOM92817234', 'SUCCESS', '{"plan": "S-PLAN-YEARLY"}'::jsonb, 'https://momo.vn/pay/order3', 'INV-202610-003', '14.161.22.10', '{"os": "iOS 18"}'::jsonb, 'REFSTUD03', 'IDEMP_ORD_003', NOW() - INTERVAL '1 day'),
(4, 1, 3990000.00, 0, 3990000.00, 'STRIPE', 'ch_stripe_992123', 'SUCCESS', '{"plan": "S-PLAN-LIFETIME"}'::jsonb, NULL, 'INV-202610-004', '127.0.0.1', '{"browser": "Chrome"}'::jsonb, NULL, 'IDEMP_ORD_004', NOW() - INTERVAL '5 hours'),
(5, 3, 199000.00, 0, 199000.00, 'VNPAY', 'VNP99182374', 'SUCCESS', '{"plan": "S-PLAN-MONTHLY"}'::jsonb, NULL, 'INV-202609-005', '14.161.22.10', '{"os": "Android"}'::jsonb, NULL, 'IDEMP_ORD_005', NOW() - INTERVAL '35 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.orders_id_seq', (SELECT MAX(id) FROM payment.orders));

-- 3. Real Subscriptions for active count
INSERT INTO payment.subscriptions (
    id, user_id, plan_id, store, store_subscription_id, current_period_start, current_period_end, status, cancel_at_period_end
) VALUES
(2, 2, 2, 'STRIPE', 'sub_teacher_john_01', NOW() - INTERVAL '5 days', NOW() + INTERVAL '360 days', 'ACTIVE', FALSE),
(3, 1, 4, 'STRIPE', 'sub_admin_lifetime_01', NOW() - INTERVAL '10 days', NOW() + INTERVAL '3650 days', 'ACTIVE', FALSE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.subscriptions_id_seq', (SELECT MAX(id) FROM payment.subscriptions));
