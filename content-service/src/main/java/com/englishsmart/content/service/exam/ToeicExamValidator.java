package com.englishsmart.content.service.exam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Kiểm tra đề sau khi chuẩn hoá. Lỗi (errors) chặn xuất bản; cảnh báo (warnings) chỉ để quản trị viên xem lại.
 * Áp dụng cấu trúc ETS cho TOEIC_FULL (200 câu, 7 phần) và các luật theo phần cho TOEIC_MINI; đề loại khác chỉ
 * kiểm tra luật chung (số câu, đáp án).
 */
public final class ToeicExamValidator {

    /** Khoảng số câu của từng phần trong đề TOEIC đầy đủ. */
    private static final int[][] PART_RANGES = {{1, 6}, {7, 31}, {32, 70}, {71, 100}, {101, 130}, {131, 146}, {147, 200}};
    private static final int REPEAT_LIMIT = 3;

    private ToeicExamValidator() {
    }

    public record Issue(String code, String message, List<Integer> questionNumbers) {
    }

    public record Report(List<Issue> errors, List<Issue> warnings, Map<Integer, Integer> partCounts,
                         Map<String, Integer> answerCounts, int totalQuestions) {
        public boolean hasErrors() {
            return !errors.isEmpty();
        }

        /** Tóm tắt ngắn để trả về khi chặn xuất bản. */
        public String summary(int limit) {
            return errors.stream().limit(limit).map(Issue::message).collect(Collectors.joining("; "))
                    + (errors.size() > limit ? "; … và " + (errors.size() - limit) + " lỗi khác" : "");
        }
    }

    public static int expectedPart(int questionNumber) {
        for (int p = 0; p < PART_RANGES.length; p++) {
            if (questionNumber >= PART_RANGES[p][0] && questionNumber <= PART_RANGES[p][1]) return p + 1;
        }
        return 0;
    }

    public static Report validate(String category, List<Map<String, Object>> questions) {
        String cat = category == null ? "" : category.toUpperCase(Locale.ROOT);
        boolean toeic = cat.startsWith("TOEIC");
        boolean full = "TOEIC_FULL".equals(cat);
        List<Issue> errors = new ArrayList<>();
        List<Issue> warnings = new ArrayList<>();
        Map<Integer, Integer> partCounts = new TreeMap<>();
        Map<String, Integer> answerCounts = new TreeMap<>();
        List<Map<String, Object>> qs = questions == null ? List.of() : questions;

        if (qs.isEmpty()) {
            errors.add(new Issue("NO_QUESTIONS", "Đề chưa có câu hỏi nào", List.of()));
            return new Report(errors, warnings, partCounts, answerCounts, 0);
        }

        Collector c = new Collector();
        Map<Integer, Integer> seenNumbers = new TreeMap<>();
        for (Map<String, Object> q : qs) {
            Integer n = ExamQuestionNormalizer.firstInt(q.get("questionNumber"));
            if (n == null) {
                c.err("NO_NUMBER", "thiếu số thứ tự câu", 0);
                continue;
            }
            seenNumbers.merge(n, 1, Integer::sum);
            Integer part = ExamQuestionNormalizer.firstInt(q.get("part"));
            if (part != null) partCounts.merge(part, 1, Integer::sum);
            checkQuestion(q, n, part == null ? 0 : part, toeic, full, c, answerCounts);
        }

        List<Integer> dupNumbers = seenNumbers.entrySet().stream().filter(e -> e.getValue() > 1).map(Map.Entry::getKey).toList();
        if (!dupNumbers.isEmpty()) errors.add(new Issue("DUP_NUMBER", "Số thứ tự câu bị trùng", dupNumbers));
        if (full) {
            Set<Integer> missing = new TreeSet<>();
            for (int i = 1; i <= 200; i++) if (!seenNumbers.containsKey(i)) missing.add(i);
            List<Integer> extra = seenNumbers.keySet().stream().filter(i -> i < 1 || i > 200).toList();
            if (!missing.isEmpty()) errors.add(new Issue("MISSING_NUMBERS", "Đề TOEIC đầy đủ phải có đủ câu 1–200, đang thiếu " + missing.size() + " câu", List.copyOf(missing)));
            if (!extra.isEmpty()) errors.add(new Issue("EXTRA_NUMBERS", "Có câu nằm ngoài khoảng 1–200", extra));
        }
        if (toeic) {
            checkClusters(qs, 3, 3, c);
            checkClusters(qs, 4, 3, c);
            checkRepeatedQuestions(qs, c);
        }
        checkAnswerBalance(answerCounts, qs.size(), toeic, warnings);

        errors.addAll(c.toIssues(true));
        warnings.addAll(0, c.toIssues(false));
        return new Report(errors, warnings, partCounts, answerCounts, qs.size());
    }

    @SuppressWarnings("unchecked")
    private static void checkQuestion(Map<String, Object> q, int n, int part, boolean toeic, boolean full,
                                      Collector c, Map<String, Integer> answerCounts) {
        if (toeic && (part < 1 || part > 7)) {
            c.err("BAD_PART", "thiếu hoặc sai số Part (1–7)", n);
        } else if (full && expectedPart(n) != part) {
            c.err("PART_RANGE", "nằm sai Part (câu " + n + " phải thuộc Part " + expectedPart(n) + ")", n);
        }

        List<Map<String, Object>> options = q.get("options") instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
        int want = part == 2 ? 3 : 4;
        if (options.size() < 2) {
            c.err("FEW_OPTIONS", "thiếu đáp án lựa chọn", n);
        } else if (toeic && options.size() != want) {
            c.err("OPTION_COUNT", "Part " + part + " phải có " + want + " đáp án", n);
        }
        Set<String> keys = new TreeSet<>();
        for (Map<String, Object> o : options) {
            String key = String.valueOf(o.get("key"));
            if (!keys.add(key)) c.err("DUP_OPTION_KEY", "trùng ký hiệu đáp án", n);
            if (ExamQuestionNormalizer.isBlank(o.get("text"))) c.err("EMPTY_OPTION", "có đáp án để trống", n);
        }
        Object answer = q.get("correctAnswer");
        if (ExamQuestionNormalizer.isBlank(answer)) {
            c.err("NO_ANSWER", "thiếu đáp án đúng", n);
        } else if (!keys.contains(String.valueOf(answer))) {
            c.err("ANSWER_NOT_IN_OPTIONS", "đáp án đúng không nằm trong các lựa chọn", n);
        } else {
            answerCounts.merge(String.valueOf(answer), 1, Integer::sum);
        }

        if (!toeic) {
            if (ExamQuestionNormalizer.isBlank(q.get("questionText"))) c.warn("NO_TEXT", "chưa có nội dung câu hỏi", n);
            return;
        }
        boolean listening = part >= 1 && part <= 4;
        if (part == 1 && ExamQuestionNormalizer.isBlank(q.get("imageUrl"))) c.err("NO_IMAGE", "Part 1 thiếu ảnh", n);
        if (listening && ExamQuestionNormalizer.isBlank(q.get("audioScript")) && ExamQuestionNormalizer.isBlank(q.get("audioUrl"))) {
            c.err("NO_AUDIO", "câu nghe thiếu cả lời thoại lẫn file audio", n);
        } else if (listening && ExamQuestionNormalizer.isBlank(q.get("audioUrl"))) {
            c.warn("NO_AUDIO_FILE", "chưa có file audio (app sẽ đọc bằng giọng máy)", n);
        }
        if ((part == 3 || part == 4 || part == 5 || part == 7) && ExamQuestionNormalizer.isBlank(q.get("questionText"))) {
            c.err("NO_TEXT", "thiếu nội dung câu hỏi", n);
        }
        if ((part == 6 || part == 7) && ExamQuestionNormalizer.isBlank(q.get("passageText")) && q.get("passage") == null) {
            c.err("NO_PASSAGE", "Part " + part + " thiếu đoạn văn", n);
        }
        if (ExamQuestionNormalizer.isBlank(q.get("explanationVi")) && ExamQuestionNormalizer.isBlank(q.get("explanation"))) {
            c.warn("NO_EXPLANATION", "chưa có giải thích đáp án", n);
        }
    }

    /** Part 3/4: mỗi đoạn hội thoại / bài nói đi kèm đúng `size` câu. */
    private static void checkClusters(List<Map<String, Object>> qs, int part, int size, Collector c) {
        Map<String, List<Integer>> groups = new LinkedHashMap<>();
        qs.stream()
                .filter(q -> Objects.equals(ExamQuestionNormalizer.firstInt(q.get("part")), part))
                .sorted(Comparator.comparing(q -> ExamQuestionNormalizer.firstInt(q.get("questionNumber")), Comparator.nullsLast(Comparator.naturalOrder())))
                .forEach(q -> {
                    Integer n = ExamQuestionNormalizer.firstInt(q.get("questionNumber"));
                    String script = String.valueOf(q.getOrDefault("audioScript", "")).strip();
                    String audio = String.valueOf(q.getOrDefault("audioUrl", "")).strip();
                    String key = !script.isEmpty() ? "s:" + script : (!audio.isEmpty() && !"null".equals(audio) ? "u:" + audio : "n:" + n);
                    groups.computeIfAbsent(key, k -> new ArrayList<>()).add(n);
                });
        for (List<Integer> g : groups.values()) {
            if (g.size() != size) {
                c.warnGroup("CLUSTER_SIZE", "Part " + part + ": nhóm câu " + g.get(0) + "–" + g.get(g.size() - 1)
                        + " có " + g.size() + " câu dùng chung lời thoại (chuẩn là " + size + ")", g);
            }
        }
    }

    /** Cùng câu hỏi + cùng bộ đáp án lặp lại ở nhiều nhóm: dấu hiệu đề sinh theo khuôn, đáp án gần như chắc chắn sai. */
    @SuppressWarnings("unchecked")
    private static void checkRepeatedQuestions(List<Map<String, Object>> qs, Collector c) {
        Map<String, List<Integer>> seen = new LinkedHashMap<>();
        for (Map<String, Object> q : qs) {
            Integer part = ExamQuestionNormalizer.firstInt(q.get("part"));
            String text = String.valueOf(q.getOrDefault("questionText", "")).strip().toLowerCase(Locale.ROOT);
            if (part == null || part <= 2 || part == 6 || text.isEmpty() || "null".equals(text)) continue;
            List<Map<String, Object>> options = q.get("options") instanceof List<?> l ? (List<Map<String, Object>>) l : List.of();
            String sig = text + "|" + options.stream().map(o -> String.valueOf(o.get("text")).strip().toLowerCase(Locale.ROOT)).collect(Collectors.joining("|"));
            seen.computeIfAbsent(sig, k -> new ArrayList<>()).add(ExamQuestionNormalizer.firstInt(q.get("questionNumber")));
        }
        for (List<Integer> nums : seen.values()) {
            if (nums.size() >= REPEAT_LIMIT) {
                c.errGroup("REPEATED_QUESTION", "Câu hỏi và đáp án lặp y hệt ở " + nums.size() + " câu (" + nums.get(0) + ", " + nums.get(1)
                        + ", …): mỗi đoạn hội thoại/bài đọc cần câu hỏi riêng", nums);
            } else if (nums.size() == 2) {
                c.warnGroup("DUP_QUESTION", "Câu " + nums.get(0) + " và " + nums.get(1) + " trùng nội dung", nums);
            }
        }
    }

    private static void checkAnswerBalance(Map<String, Integer> counts, int total, boolean toeic, List<Issue> warnings) {
        int scored = counts.values().stream().mapToInt(Integer::intValue).sum();
        if (scored < 20) return;
        counts.entrySet().stream().max(Map.Entry.comparingByValue()).ifPresent(top -> {
            if (top.getValue() * 100 / scored > 45) {
                warnings.add(new Issue("ANSWER_SKEW", "Đáp án " + top.getKey() + " chiếm " + top.getValue() + "/" + scored
                        + " câu, học viên dễ đoán mò", List.of()));
            }
        });
        if (toeic && total >= 100 && !counts.containsKey("D")) {
            warnings.add(new Issue("NO_D_ANSWER", "Không có câu nào đáp án đúng là D", List.of()));
        }
    }

    /** Gom lỗi cùng loại để báo một dòng kèm danh sách câu, tránh hàng trăm dòng giống nhau. */
    private static final class Collector {
        private final Map<String, Issue> errors = new LinkedHashMap<>();
        private final Map<String, Issue> warnings = new LinkedHashMap<>();
        private final List<Issue> groupErrors = new ArrayList<>();
        private final List<Issue> groupWarnings = new ArrayList<>();

        void err(String code, String what, int n) {
            add(errors, code, what, n);
        }

        void warn(String code, String what, int n) {
            add(warnings, code, what, n);
        }

        void errGroup(String code, String message, List<Integer> nums) {
            groupErrors.add(new Issue(code, message, nums));
        }

        void warnGroup(String code, String message, List<Integer> nums) {
            groupWarnings.add(new Issue(code, message, nums));
        }

        private static void add(Map<String, Issue> into, String code, String what, int n) {
            into.compute(code + "|" + what, (k, v) -> {
                List<Integer> nums = v == null ? new ArrayList<>() : new ArrayList<>(v.questionNumbers());
                nums.add(n);
                return new Issue(code, what, nums);
            });
        }

        List<Issue> toIssues(boolean isError) {
            List<Issue> out = new ArrayList<>();
            for (Issue i : (isError ? errors : warnings).values()) {
                List<Integer> nums = i.questionNumbers();
                String head = nums.size() == 1 ? "Câu " + nums.get(0) : nums.size() + " câu (" + preview(nums) + ")";
                out.add(new Issue(i.code(), head + ": " + i.message(), nums));
            }
            out.addAll(isError ? groupErrors : groupWarnings);
            return out;
        }

        private static String preview(List<Integer> nums) {
            String s = nums.stream().limit(6).map(String::valueOf).collect(Collectors.joining(", "));
            return nums.size() > 6 ? s + ", …" : s;
        }
    }
}
