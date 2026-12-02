"""Kiểm thử chấm phát âm bằng thuật toán: Levenshtein, G2P/PER, lỗi điển hình người Việt, VAD đo trôi chảy."""
import io
import math
import os
import struct
import unittest
import wave

for key, value in {
    'JWT_SECRET': 'test_secret_with_at_least_32_characters_12345',
    'GEMINI_API_KEY': 'test-key', 'DB_HOST': 'localhost',
    'DB_USER': 'test', 'DB_PASSWORD': 'test-password',
}.items():
    os.environ.setdefault(key, value)

from assessment import audio_fluency, speech_metrics as sm
from agents.pronunciation_agent import normalize_assessment


def tone_wav(pattern, rate=16000):
    """WAV tổng hợp: pattern = [(giây, có_tiếng)], tiếng = sóng sin 220 Hz, lặng = nhiễu rất nhỏ."""
    frames = bytearray()
    t = 0
    for seconds, voiced in pattern:
        for _ in range(int(seconds * rate)):
            amp = 0.5 * math.sin(2 * math.pi * 220 * t / rate) if voiced else 0.0005 * ((t * 7919) % 13 - 6) / 6
            frames += struct.pack("<h", int(amp * 32767))
            t += 1
    buf = io.BytesIO()
    with wave.open(buf, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(rate)
        w.writeframes(bytes(frames))
    return buf.getvalue()


class AlignmentTest(unittest.TestCase):
    def test_levenshtein_backtrace(self):
        ops = [o[0] for o in sm.align(list("kitten"), list("sitting"))]
        self.assertEqual(ops.count("sub"), 2)
        self.assertEqual(ops.count("ins"), 1)

    def test_perfect_reading(self):
        a = sm.analyze("I like green apples", "I like green apples.")
        self.assertEqual((a["accuracy"], a["wer"], a["per"]), (100.0, 0.0, 0.0))

    def test_missing_and_extra_words(self):
        a = sm.analyze("she sells sea shells", "she sea shells um shells")
        self.assertEqual(a["counts"]["del"] + a["counts"]["sub"] >= 1, True)
        self.assertGreater(a["wer"], 0)
        self.assertLess(a["accuracy"], 100)

    def test_near_miss_gets_partial_credit(self):
        near = sm.analyze("think", "sink", single_word=True)["accuracy"]
        far = sm.analyze("think", "banana", single_word=True)["accuracy"]
        self.assertGreater(near, far)
        self.assertGreater(near, 50)


class VietnameseL1Test(unittest.TestCase):
    def test_th_stopping_and_final_s(self):
        a = sm.analyze("I think three things", "I sink tree thing")
        codes = {e["code"] for e in a["phone_errors"]}
        self.assertIn("TH_STOPPING", codes)
        self.assertIn("FINAL_S_DROP", codes)
        fb = sm.to_feedback(a)
        self.assertEqual(fb[0]["phoneme"], "/θ/")
        self.assertTrue(all(item["source"] == "algorithm" for item in fb))

    def test_final_consonant_drop(self):
        a = sm.analyze("good night", "good nigh")
        self.assertIn("FINAL_CONSONANT_DROP", {e["code"] for e in a["phone_errors"]})

    def test_word_level_errors_for_storage(self):
        items = sm.word_level_errors(sm.analyze("I think so", "I sink"))
        codes = {i["code"] for i in items}
        self.assertIn("WORD:WORD_MISSING", codes)
        self.assertIn("PH:TH_STOPPING", codes)


class FluencyTest(unittest.TestCase):
    def test_vad_counts_pauses(self):
        audio = tone_wav([(0.3, False), (1.0, True), (0.8, False), (1.0, True), (0.3, False)])
        m = audio_fluency.measure(audio, word_count=5)
        self.assertEqual(m["pause_count"], 1)
        self.assertEqual(m["long_pause_count"], 1)
        self.assertAlmostEqual(m["speaking_span_s"], 2.8, delta=0.1)

    def test_smooth_speech_scores_higher(self):
        smooth = audio_fluency.measure(tone_wav([(0.2, False), (3.0, True), (0.2, False)]), word_count=7)
        choppy = audio_fluency.measure(tone_wav([(0.2, False), (0.6, True), (1.0, False), (0.6, True), (1.0, False),
                                                 (0.6, True), (0.2, False)]), word_count=7)
        self.assertGreater(smooth["fluency_score"], choppy["fluency_score"])

    def test_undecodable_audio_returns_none(self):
        self.assertIsNone(audio_fluency.measure(b"not audio" * 200, word_count=5))

    def test_too_few_words_not_measured(self):
        self.assertIsNone(audio_fluency.measure(tone_wav([(1.0, True)]), word_count=1))


class CombineTest(unittest.TestCase):
    RAW = {"stress": 80, "intonation": 70, "fluency": 40, "phonemeErrors": [{"phoneme": "/θ/", "issue": "x"}]}

    def test_measured_fluency_replaces_llm_and_algorithm_phonemes_first(self):
        analysis = sm.analyze("I think so", "I sink so")
        result = normalize_assessment(self.RAW, "I sink so", "I think so", analysis, {"fluency_score": 90.0})
        self.assertEqual(result["accuracyScore"], analysis["accuracy"])
        self.assertEqual(result["llmFluencyScore"], 40.0)
        self.assertEqual(result["fluencyScore"], min(90.0, analysis["accuracy"] + 25))
        self.assertEqual(result["phonemeErrors"][0]["source"], "algorithm")
        self.assertEqual(len([p for p in result["phonemeErrors"] if p["phoneme"] == "/θ/"]), 1)


if __name__ == "__main__":
    unittest.main()
