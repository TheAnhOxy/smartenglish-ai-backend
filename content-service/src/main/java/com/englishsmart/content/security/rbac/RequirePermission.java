package com.englishsmart.content.security.rbac;

import java.lang.annotation.*;

/**
 * Annotation khai báo kiểm tra quyền hạn và phạm vi dữ liệu (RBAC + Data Scope).
 * Được Spring AOP (@Around) chặn và đánh giá trước khi Controller / Service thực thi.
 *
 * Cách sử dụng:
 * 1. Chỉ định chuỗi permission trực tiếp:
 *    {@code @RequirePermission("vocab:manage")}
 *    {@code @RequirePermission(value = "student:read", scope = DataScope.SELF)}
 *
 * 2. Chỉ định rõ Resource và Action:
 *    {@code @RequirePermission(resource = "STUDENT", action = "READ", scope = DataScope.SELF)}
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {

    /**
     * Tên quyền hạn dạng "resource:action" (vd: "vocab:manage", "student:read", "course:create")
     */
    String value() default "";

    /**
     * Tên phân hệ nghiệp vụ / Resource (vd: "STUDENT", "CLASS", "COURSE", "VOCABULARY", "EXAM")
     */
    String resource() default "";

    /**
     * Hành động cụ thể (vd: "READ", "WRITE", "DELETE", "MANAGE", "PUBLISH")
     */
    String action() default "READ";

    /**
     * Phạm vi dữ liệu yêu cầu (ALL, SELF, CLASS, PUBLIC, DEFAULT).
     * Mặc định DEFAULT: lấy DataScope được gán cho Role trong Ma trận phân quyền.
     */
    DataScope scope() default DataScope.DEFAULT;

    /**
     * Tên tham số trong method để đối soát quyền sở hữu (SELF check).
     * Ví dụ: "teacherId", "studentId", "userId".
     */
    String targetIdParam() default "";
}

