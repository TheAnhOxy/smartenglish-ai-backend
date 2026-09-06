-- =====================================================================
-- SEED DATA: AUTH SERVICE (schema: auth)
-- ID kiểu BIGINT (Long), mật khẩu mã hóa BCrypt của chuỗi: 'Password123@'
-- Hash: $2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG
-- =====================================================================

-- 1. Bảng auth.users: Seed 3 tài khoản với 3 vai trò khác nhau (admin, teacher, student)
INSERT INTO auth.users (
    id, email, phone, password_hash, display_name, avatar_url, role, plan,
    cefr_level, target_goal, ui_language, timezone, tts_voice, tts_speed,
    is_active, is_email_verified, username, bio, country_code, referral_code,
    referred_by, daily_goal_xp, onboarding_completed, failed_login_attempts
) VALUES
      (
          1,
          'admin@smartenglish.com',
          '0901000001',
          '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
          'Quản trị viên Hệ thống',
          '[https://images.unsplash.com/photo-1534528741775-53994a69daeb](https://images.unsplash.com/photo-1534528741775-53994a69daeb)',
          'admin',
          'lifetime',
          'C2',
          'Hệ thống & Vận hành',
          'vi',
          'Asia/Ho_Chi_Minh',
          'en-US',
          1.0,
          TRUE,
          TRUE,
          'admin_root',
          'Tài khoản quản trị cao cấp SmartEnglish AI',
          'VN',
          'REFADMIN01',
          NULL,
          100,
          TRUE,
          0
      ),
      (
          2,
          'teacher.john@smartenglish.com',
          '0901000002',
          '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
          'Thầy John Smith',
          '[https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d](https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d)',
          'teacher',
          'premium_yearly',
          'C1',
          'Giảng dạy IELTS & Giao tiếp',
          'vi',
          'Asia/Ho_Chi_Minh',
          'en-US',
          1.0,
          TRUE,
          TRUE,
          'john_smith',
          'Giảng viên tiếng Anh với 8 năm kinh nghiệm luyện thi',
          'VN',
          'REFTEACH02',
          NULL,
          80,
          TRUE,
          0
      ),
      (
          3,
          'student.theanh@gmail.com',
          '0901000003',
          '$2a$10$wT8K8hD8g6U1m4F9yN7Y.Oq7gq6cE7P/e5.0v0k6WJ6G8Z5Zg5JpG',
          'Nguyễn Thế Anh',
          '[https://images.unsplash.com/photo-1535713875002-d1d0cf377fde](https://images.unsplash.com/photo-1535713875002-d1d0cf377fde)',
          'student',
          'premium_monthly',
          'B1',
          'TOEIC_750',
          'vi',
          'Asia/Ho_Chi_Minh',
          'en-US',
          1.0,
          TRUE,
          TRUE,
          'theanh_oxy',
          'Học viên đam mê công nghệ và tiếng Anh',
          'VN',
          'REFSTUD03',
          2,
          50,
          TRUE,
          0
      )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.users_id_seq', (SELECT MAX(id) FROM auth.users));

-- 2. Bảng auth.oauth_accounts
INSERT INTO auth.oauth_accounts (
    id, user_id, provider, provider_uid, access_token, refresh_token, token_expires_at, profile_data
) VALUES
    (
        1,
        3,
        'google',
        'google_sub_10982348712398712',
        'mock_google_access_token_xyz123',
        'mock_google_refresh_token_abc456',
        NOW() + INTERVAL '30 days',
        '{"email": "student.theanh@gmail.com", "name": "Nguyễn Thế Anh", "picture": "[https://lh3.googleusercontent.com/a/mock](https://lh3.googleusercontent.com/a/mock)"}'::jsonb
    )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.oauth_accounts_id_seq', (SELECT MAX(id) FROM auth.oauth_accounts));

-- 3. Bảng auth.refresh_tokens
INSERT INTO auth.refresh_tokens (
    id, user_id, token_hash, device_info, ip_address, expires_at, revoked_at, user_agent, last_used_at
) VALUES
    (
        1,
        3,
        'mock_hash_refresh_token_66723491823749812739481237',
        '{"os": "Android 14", "model": "Pixel 8 Pro", "app": "SmartEnglish_Mobile"}'::jsonb,
        '14.161.22.10',
        NOW() + INTERVAL '7 days',
        NULL,
        'SmartEnglish-MobileApp/1.0.0 (Android 14; Build/UP1A.231005.007)',
        NOW()
    )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.refresh_tokens_id_seq', (SELECT MAX(id) FROM auth.refresh_tokens));

-- 4. Bảng auth.user_devices
INSERT INTO auth.user_devices (
    id, user_id, device_fingerprint, device_name, platform, app_version, is_trusted, last_active_at
) VALUES
      (
          1,
          3,
          'dfp_pixel8_pro_98124098124',
          'Google Pixel 8 Pro (Thế Anh)',
          'android',
          '1.0.0',
          TRUE,
          NOW()
      ),
      (
          2,
          3,
          'dfp_macbook_m2_12389123891',
          'MacBook Pro M2 (Chrome)',
          'web',
          '1.0.0',
          TRUE,
          NOW() - INTERVAL '2 hours'
      )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.user_devices_id_seq', (SELECT MAX(id) FROM auth.user_devices));

-- 5. Bảng auth.verification_tokens
INSERT INTO auth.verification_tokens (
    id, user_id, purpose, token_hash, otp_code, channel, attempts, expires_at, used_at
) VALUES
      (
          1,
          3,
          'phone_otp',
          NULL,
          '686868',
          'sms',
          0,
          NOW() + INTERVAL '10 minutes',
          NOW()
      ),
      (
          2,
          3,
          'password_reset',
          'token_hash_reset_pw_9918237198273918273',
          NULL,
          'email',
          0,
          NOW() + INTERVAL '15 minutes',
          NULL
      )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.verification_tokens_id_seq', (SELECT MAX(id) FROM auth.verification_tokens));

-- 6. Bảng auth.admin_audit_logs
INSERT INTO auth.admin_audit_logs (
    id, actor_id, action, target_service, target_type, target_id, before_data, after_data, reason, ip_address
) VALUES
    (
        1,
        1,
        'upgrade_premium_plan',
        'auth-service',
        'user',
        3,
        '{"plan": "free"}'::jsonb,
        '{"plan": "premium_monthly", "duration_days": 30}'::jsonb,
        'Kích hoạt gói trải nghiệm cho học viên khóa luận',
        '118.69.182.50'
    )
    ON CONFLICT (id) DO NOTHING;

SELECT setval('auth.admin_audit_logs_id_seq', (SELECT MAX(id) FROM auth.admin_audit_logs));