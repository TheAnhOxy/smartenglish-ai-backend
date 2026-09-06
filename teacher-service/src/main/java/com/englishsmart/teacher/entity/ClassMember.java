package com.englishsmart.teacher.entity;

import com.englishsmart.teacher.enums.ClassMemberRole;
import com.englishsmart.teacher.enums.ClassMemberStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.io.Serializable;
import java.time.OffsetDateTime;

@Entity
@Table(name = "class_members", schema = "teacher")
@IdClass(ClassMemberId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ClassMember {
    @Id
    @Column(name = "class_id")
    private Long classId; // Lớp học tham gia

    @Id
    @Column(name = "user_id")
    private Long userId; // Thành viên tham gia

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id", insertable = false, updatable = false)
    private ClassEntity clazz;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ClassMemberRole role; // Vai trò: student, assistant_teacher

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private OffsetDateTime joinedAt; // Thời điểm tham gia lớp

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ClassMemberStatus status; // Tình trạng học viên trong lớp
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class ClassMemberId implements Serializable {
    private Long classId;
    private Long userId;
}
