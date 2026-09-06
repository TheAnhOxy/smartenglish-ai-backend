package com.englishsmart.learning.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.util.List;

@Entity
@Table(name = "league_rooms", schema = "learning")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeagueRoom {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Khóa chính phòng thi đấu

    @Column(length = 20)
    private String leagueLevel; // Cấp giải đấu phòng

    private LocalDate weekStart; // Ngày bắt đầu tuần thi đấu

    private LocalDate weekEnd; // Ngày kết thúc tuần thi đấu

    private Short promotionZone; // Số thứ hạng đầu được thăng hạng

    private Short relegationZone; // Số thứ hạng cuối bị rớt hạng

    @OneToMany(mappedBy = "leagueRoom", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<LeagueMember> members;
}
