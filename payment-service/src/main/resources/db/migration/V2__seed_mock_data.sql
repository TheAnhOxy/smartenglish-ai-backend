-- =====================================================================
-- SEED DATA: PAYMENT SERVICE (schema: payment)
-- ID kiểu BIGINT (Long)
-- User IDs referenced: 3 (student Thế Anh)
-- =====================================================================

-- 1. Bảng payment.orders
INSERT INTO payment.orders (
    id, user_id, amount_original, discount_amount, amount_final, gateway, gateway_txn_id, status, metadata, refunded_at, refund_reason, payment_url, invoice_number, ip_address, device_info, affiliate_code, idempotency_key, created_at
) VALUES
(1, 3, 199000.00, 50000.00, 149000.00, 'VNPAY', 'VNP14892312', 'SUCCESS', '{"plan": "premium_monthly"}'::jsonb, NULL, NULL, 'https://vnpay.vn/pay/12345', 'INV-202609-001', '14.161.22.10', '{"os": "Android 14"}'::jsonb, 'REFSTUD03', 'IDEMP_ORDER_001', NOW() - INTERVAL '15 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.orders_id_seq', (SELECT MAX(id) FROM payment.orders));

-- 2. Bảng payment.coupons
INSERT INTO payment.coupons (
    id, code, discount_type, discount_value, max_uses, used_count, plan_ids, min_order_vnd, valid_from, valid_until, max_uses_per_user, coupon_type, first_purchase_only
) VALUES
(1, 'SMART50K', 'FIXED', 50000.00, 500, 45, ARRAY[1, 2], 100000.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '60 days', 1, 'PUBLIC', TRUE),
(2, 'WELCOME20', 'PERCENT', 20.00, 1000, 120, ARRAY[1], 50000.00, NOW() - INTERVAL '30 days', NOW() + INTERVAL '90 days', 1, 'WELCOME_BACK', FALSE)
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.coupons_id_seq', (SELECT MAX(id) FROM payment.coupons));

-- 3. Bảng payment.coupon_usages
INSERT INTO payment.coupon_usages (coupon_id, order_id, user_id, used_at) VALUES
(1, 1, 3, NOW() - INTERVAL '15 days')
ON CONFLICT (coupon_id, order_id) DO NOTHING;

-- 4. Bảng payment.subscriptions
INSERT INTO payment.subscriptions (
    id, user_id, plan_id, store, store_subscription_id, current_period_start, current_period_end, status, cancel_at_period_end, cancelled_at, cancel_reason
) VALUES
(1, 3, 1, 'STRIPE', 'sub_stripe_88123981273918', NOW() - INTERVAL '15 days', NOW() + INTERVAL '15 days', 'ACTIVE', FALSE, NULL, NULL)
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.subscriptions_id_seq', (SELECT MAX(id) FROM payment.subscriptions));

-- 5. Bảng payment.webhook_events
INSERT INTO payment.webhook_events (
    id, gateway, gateway_event_id, order_id, payload, processed_at, created_at
) VALUES
(1, 'VNPAY', 'EVT_VNP_99182371982', 1, '{"vnp_ResponseCode": "00", "vnp_TxnRef": "VNP14892312"}'::jsonb, NOW() - INTERVAL '15 days', NOW() - INTERVAL '15 days')
ON CONFLICT (id) DO NOTHING;

SELECT setval('payment.webhook_events_id_seq', (SELECT MAX(id) FROM payment.webhook_events));
