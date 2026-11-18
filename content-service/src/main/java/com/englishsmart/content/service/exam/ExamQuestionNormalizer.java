package com.englishsmart.content.service.exam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Đưa câu hỏi đề thi nhập từ nhiều nguồn (JSON tự soạn, Excel/CSV, đề cũ) về một dạng thống nhất
 * mà app học viên và trang quản trị cùng đọc được:
 * <pre>
 * { questionNumber: 12, part: 2, options: [{key:"A", label:"A", text:"..."}], correctAnswer: "B", ... }
 * </pre>
 * Các trường khác giữ nguyên. Không đoán bừa: giá trị không hiểu được thì để trống cho bước kiểm tra báo lỗi.
 */
public final class ExamQuestionNormalizer {

    private static final Pattern FIRST_INT = Pattern.compile("(\\d+)");
    private static final Pattern ANSWER_LETTER = Pattern.compile("^\\(?\\s*([A-Da-d])\\s*[).:]?\\s*$");
    private static final String[] KEYS = {"A", "B", "C", "D", "E"};

    private ExamQuestionNormalizer() {
    }

    public static List<Map<String, Object>> normalize(List<Map<String, Object>> questions, String category) {
        if (questions == null) return new ArrayList<>();
        boolean toeicFull = "TOEIC_FULL".equalsIgnoreCase(category);
        List<Map<String, Object>> out = new ArrayList<>(questions.size());
        for (Map<String, Object> raw : questions) {
            if (raw == null) continue;
            out.add(normalizeOne(raw, toeicFull));
        }
        return out;
    }

    static Map<String, Object> normalizeOne(Map<String, Object> raw, boolean toeicFull) {
        Map<String, Object> q = new LinkedHashMap<>(raw);

        Integer number = firstInt(first(raw, "questionNumber", "number", "no", "questionNo", "stt"));
        if (number != null) q.put("questionNumber", number);

        Integer part = firstInt(first(raw, "part", "partNumber", "toeicPart"));
        if (part == null && toeicFull && number != null) part = ToeicExamValidator.expectedPart(number);
        if (part != null) q.put("part", part);

        List<Map<String, Object>> options = normalizeOptions(raw);
        if (!options.isEmpty()) q.put("options", options);

        String answer = normalizeAnswer(first(raw, "correctAnswer", "answer", "correct", "correct_answer"), options);
        if (answer != null) q.put("correctAnswer", answer);

        for (String field : List.of("questionText", "audioScript", "passageText", "explanation", "explanationVi",
                "imageUrl", "audioUrl")) {
            Object v = q.get(field);
            if (v instanceof String s) q.put(field, s.strip());
        }
        if (isBlank(q.get("explanationVi")) && !isBlank(q.get("explanation"))) q.put("explanationVi", q.get("explanation"));
        if (isBlank(q.get("id")) && number != null) q.put("id", "q" + number);
        return q;
    }

    /** Nhận: [{key,text}], ["...", "..."], {"A": "...", "B": "..."}, hoặc optionA..optionD / A..D ở cấp câu hỏi. */
    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> normalizeOptions(Map<String, Object> raw) {
        Object value = first(raw, "options", "choices", "answers");
        List<Map<String, Object>> out = new ArrayList<>();
        if (value instanceof List<?> list) {
            for (int i = 0; i < list.size() && i < KEYS.length; i++) {
                Object item = list.get(i);
                if (item instanceof Map<?, ?> m) {
                    Map<String, Object> o = (Map<String, Object>) m;
                    String key = letterOrNull(o.get("key"));
                    if (key == null) key = letterOrNull(o.get("label"));
                    if (key == null) key = letterOrNull(o.get("id"));
                    if (key == null) key = KEYS[i];
                    String text = textOf(o.get("text"));
                    if (text == null) text = textOf(o.get("content"));
                    if (text == null) text = textOf(o.get("value"));
                    // Đề cũ để chữ đáp án ở label (label khác chữ cái)
                    if (text == null && o.get("label") != null && letterOrNull(o.get("label")) == null) text = textOf(o.get("label"));
                    out.add(option(key, text, o));
                } else if (item != null) {
                    out.add(option(KEYS[i], stripLetterPrefix(String.valueOf(item)), Map.of()));
                }
            }
        } else if (value instanceof Map<?, ?> map) {
            for (String k : KEYS) {
                Object t = map.get(k) != null ? map.get(k) : map.get(k.toLowerCase(Locale.ROOT));
                if (t != null) out.add(option(k, textOf(t), Map.of()));
            }
        } else {
            for (String k : KEYS) {
                Object t = first(raw, "option" + k, "option_" + k.toLowerCase(Locale.ROOT), k);
                if (t != null && !isBlank(t)) out.add(option(k, textOf(t), Map.of()));
            }
        }
        return out;
    }

    private static Map<String, Object> option(String key, String text, Map<String, Object> extra) {
        Map<String, Object> o = new LinkedHashMap<>(extra);
        o.put("key", key);
        o.put("label", key);
        o.put("text", text == null ? "" : text);
        return o;
    }

    /** "b", "(B)", "B.", 1 (chỉ số 0..3), hoặc đúng nội dung một đáp án → chữ cái A–D. */
    static String normalizeAnswer(Object value, List<Map<String, Object>> options) {
        if (value == null) return null;
        if (value instanceof Number n) {
            int i = n.intValue();
            return i >= 0 && i < options.size() ? String.valueOf(options.get(i).get("key")) : null;
        }
        String s = String.valueOf(value).strip();
        if (s.isEmpty()) return null;
        Matcher m = ANSWER_LETTER.matcher(s);
        if (m.matches()) return m.group(1).toUpperCase(Locale.ROOT);
        for (Map<String, Object> o : options) {
            if (s.equalsIgnoreCase(String.valueOf(o.get("text")).strip())) return String.valueOf(o.get("key"));
        }
        return s; // để bước kiểm tra báo "đáp án không nằm trong các lựa chọn"
    }

    private static String letterOrNull(Object v) {
        if (v == null) return null;
        Matcher m = ANSWER_LETTER.matcher(String.valueOf(v).strip());
        return m.matches() ? m.group(1).toUpperCase(Locale.ROOT) : null;
    }

    private static String stripLetterPrefix(String s) {
        return s.strip().replaceFirst("^\\(?[A-Da-d][).:]\\s+", "");
    }

    private static String textOf(Object v) {
        if (v == null) return null;
        String s = String.valueOf(v).strip();
        return s.isEmpty() ? null : s;
    }

    static Integer firstInt(Object v) {
        if (v == null) return null;
        if (v instanceof Number n) return n.intValue();
        Matcher m = FIRST_INT.matcher(String.valueOf(v));
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private static Object first(Map<String, Object> raw, String... keys) {
        for (String k : keys) {
            Object v = raw.get(k);
            if (v != null && !(v instanceof String s && s.isBlank())) return v;
        }
        return null;
    }

    static boolean isBlank(Object v) {
        return v == null || String.valueOf(v).isBlank();
    }
}
