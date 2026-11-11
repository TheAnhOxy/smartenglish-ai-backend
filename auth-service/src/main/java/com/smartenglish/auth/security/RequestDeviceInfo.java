package com.smartenglish.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;

/**
 * Thông tin thiết bị của request đăng nhập: tên thiết bị do client gửi (X-Device-Name),
 * User-Agent và IP (X-Forwarded-For do Gateway/Nginx gắn). Chỉ dùng để hiển thị danh sách phiên.
 */
public record RequestDeviceInfo(String deviceName, String userAgent, String ipAddress) {

    private static final int MAX_LEN = 255;

    public static RequestDeviceInfo fromCurrentRequest() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs)) {
            return new RequestDeviceInfo(null, null, null);
        }
        HttpServletRequest req = attrs.getRequest();
        String forwarded = req.getHeader("X-Forwarded-For");
        String ip = forwarded != null && !forwarded.isBlank() ? forwarded.split(",")[0].trim() : req.getRemoteAddr();
        return new RequestDeviceInfo(trim(req.getHeader("X-Device-Name")), trim(req.getHeader("User-Agent")), validIp(ip));
    }

    public Map<String, Object> asMap() {
        Map<String, Object> map = new HashMap<>();
        if (deviceName != null) map.put("name", deviceName);
        return map;
    }

    private static String trim(String value) {
        if (value == null || value.isBlank()) return null;
        String v = value.trim();
        return v.length() > MAX_LEN ? v.substring(0, MAX_LEN) : v;
    }

    /** Cột ip_address kiểu INET: chỉ lưu chuỗi là IP hợp lệ (không tra DNS), còn lại để null. */
    private static String validIp(String ip) {
        if (ip == null || ip.isBlank() || !ip.matches("[0-9a-fA-F:.]+")) return null;
        try {
            InetAddress.getByName(ip);
            return ip;
        } catch (Exception e) {
            return null;
        }
    }
}
