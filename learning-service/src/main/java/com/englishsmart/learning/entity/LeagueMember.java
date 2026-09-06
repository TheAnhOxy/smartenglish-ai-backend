package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Entity
@Table(name = "league_members", schema = "learning")
@IdClass(LeagueMemberId.class)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeagueMember {
    @Id
    @Column(name = "league_room_id")
    private Long leagueRoomId; // ID phòng đấu tuần

    @Id
    @Column(name = "user_id")
    private Long userId; // ID người dùng tham gia

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "league_room_id", insertable = false, updatable = false)
    private LeagueRoom leagueRoom;

    private Integer xpThisWeek; // Điểm kinh nghiệm đạt được trong tuần

    private Short rank; // Xếp hạng hiện tại trong phòng

    private Boolean promoted; // Cờ thăng hạng khi kết thúc tuần

    private Boolean relegated; // Cờ xuống hạng khi kết thúc tuần
}

@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
class LeagueMemberId implements Serializable {
    private Long leagueRoomId;
    private Long userId;
}
