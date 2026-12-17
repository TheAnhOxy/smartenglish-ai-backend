-- OTP đăng nhập Web Portal do auth-service sinh, lưu và kiểm tra (trước đây sinh ở trình duyệt).
-- Bỏ mọi ràng buộc CHECK cũ trên cột purpose (tên do PostgreSQL tự đặt), rồi tạo lại có thêm 'admin_login'.
DO $$
DECLARE
    c RECORD;
BEGIN
    FOR c IN
        SELECT con.conname
        FROM pg_constraint con
        JOIN pg_class rel ON rel.oid = con.conrelid
        JOIN pg_namespace nsp ON nsp.oid = rel.relnamespace
        WHERE nsp.nspname = 'auth'
          AND rel.relname = 'verification_tokens'
          AND con.contype = 'c'
          AND pg_get_constraintdef(con.oid) ILIKE '%purpose%'
    LOOP
        EXECUTE format('ALTER TABLE auth.verification_tokens DROP CONSTRAINT %I', c.conname);
    END LOOP;
END $$;

ALTER TABLE auth.verification_tokens
    ADD CONSTRAINT verification_tokens_purpose_check
    CHECK (purpose IN ('email_verify', 'password_reset', 'phone_otp', 'admin_login'));
