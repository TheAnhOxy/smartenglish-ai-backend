package com.englishsmart.learning.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CefrEvaluationRule {

    private CefrEvaluationRule() {}

    /**
     * Quy tắc xác định khung trình độ CEFR từ điểm phần trăm chính xác (0 - 100):
     * - >= 95.0%: C1 (Advanced)
     * - >= 80.0%: B2 (Vantage)
     * - >= 60.0%: B1 (Threshold)
     * - >= 40.0%: A2 (Waystage)
     * - <  40.0%: A1 (Breakthrough)
     */
    public static String evaluateCefr(double scorePct) {
        if (scorePct >= 95.0) return "C1";
        if (scorePct >= 80.0) return "B2";
        if (scorePct >= 60.0) return "B1";
        if (scorePct >= 40.0) return "A2";
        return "A1";
    }

    public static String evaluateCefr(BigDecimal scorePct) {
        double val = scorePct != null ? scorePct.doubleValue() : 0.0;
        return evaluateCefr(val);
    }

    public static String recommendGoal(String cefrLevel) {
        if (cefrLevel == null) return "TOEIC 650+ / B1 Preliminary";
        return switch (cefrLevel.toUpperCase()) {
            case "C2", "C1" -> "IELTS 7.5+ / C1 Advanced";
            case "B2"       -> "TOEIC 850+ / IELTS 6.5+";
            case "B1"       -> "TOEIC 650+ / B1 Preliminary";
            case "A2"       -> "TOEIC 500+ / A2 Key";
            default         -> "Xây dựng nền tảng tiếng Anh A1-A2";
        };
    }

    public static String generateFeedbackVi(String cefrLevel, int scorePct) {
        String level = cefrLevel != null ? cefrLevel : "A1";
        return switch (level) {
            case "C1", "C2" -> "Xuất sắc! Bạn có nền tảng tiếng Anh học thuật rất vững chắc (" + scorePct + "%). Bạn hoàn toàn đủ năng lực chinh phục các chứng chỉ quốc tế cấp cao.";
            case "B2"       -> "Rất tốt! Bạn đạt trình độ CEFR B2 với độ chính xác " + scorePct + "%. Hãy tập trung trau dồi các cấu trúc phức tạp và phản xạ tự nhiên.";
            case "B1"       -> "Khá tốt! Bạn đã có kiến thức ngữ pháp và từ vựng căn bản (CEFR B1 - " + scorePct + "%). Lộ trình học tiếp theo sẽ giúp bạn bứt phá lên B2.";
            case "A2"       -> "Bạn đạt trình độ A2 (" + scorePct + "%). Hãy củng cố thêm từ vựng theo chủ đề và luyện nghe thường xuyên để tự tin giao tiếp.";
            default         -> "Bạn đạt trình độ khởi đầu A1 (" + scorePct + "%). Đừng lo lắng, SmartEnglish đã chuẩn bị lộ trình từng bước từ căn bản để bạn làm chủ tiếng Anh!";
        };
    }
}
