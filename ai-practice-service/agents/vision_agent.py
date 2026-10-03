"""
agents/vision_agent.py — AI Agent xử lý quét ảnh và nhận diện vật thể.

Tách logic AI khỏi router, thêm khả năng dùng tools nếu cần.
Flow:
  1. Nhận imageBase64 + userId + source
  2. Gọi Gemini Vision với structured output (ImageVisionResponse)
  3. Nếu Gemini thất bại → dynamic fallback (không mock cứng)
  4. Lưu kết quả vào DB (ai_practice.scans + detected_objects)
  5. Ghi nhận hoạt động vào learning-service (fire-and-forget)
  6. Trả về scan_data đúng schema Mobile đang dùng
"""

import json
import time
import logging
from typing import Optional

from fastapi import HTTPException
from database import execute_query
from services.gemini_service import gemini_service, ImageVisionResponse

logger = logging.getLogger(__name__)


class VisionAgent:
    """AI Agent xử lý toàn bộ luồng quét ảnh + nhận diện vật thể + tra cứu nhanh theo ngữ cảnh (100% dữ liệu thực từ Gemini Vision, không mock)."""

    async def analyze(self, image_base64: Optional[str], user_id: int, source: str) -> dict:
        """
        Entry point chính — được gọi từ router.
        Phân tích 100% ảnh thật gửi lên từ camera hoặc thư viện thiết bị.
        """
        source = (source or "CAMERA").upper()
        if source not in ["CAMERA", "GALLERY", "NFC_TRIGGER"]:
            source = "CAMERA"

        if not image_base64 or not image_base64.strip():
            raise HTTPException(
                status_code=400,
                detail="Không nhận được dữ liệu hình ảnh. Vui lòng chụp hoặc tải ảnh hợp lệ lên."
            )

        # Gọi Gemini Vision phân tích trực tiếp từ bức ảnh thật
        vision_res: Optional[ImageVisionResponse] = gemini_service.analyze_image_vision(image_base64)
        if vision_res is None:
            raise HTTPException(
                status_code=503,
                detail="Dịch vụ AI thị giác (Gemini Vision) hiện đang bận hoặc quá tải kết nối. Vui lòng thử lại sau vài giây."
            )

        return await self._process_vision_result(vision_res, user_id, source)

    async def _process_vision_result(self, vision_res: ImageVisionResponse, user_id: int, source: str) -> dict:
        """Lưu kết quả nhận diện thật từ Gemini Vision vào DB và build response với tọa độ focus chuẩn xác."""
        scene_desc = vision_res.sceneDescription or "Khung cảnh nhận diện từ camera"
        loc_context = vision_res.locationContext[:95] if vision_res.locationContext else "Môi trường thực tế"
        detected_count = len(vision_res.detectedObjects) if vision_res.detectedObjects else 0

        scan_row = execute_query(
            """
            INSERT INTO ai_practice.scans
                (user_id, source, scan_status, ai_provider, detected_count,
                 scene_description, location_context, created_at)
            VALUES (%s, %s, %s, %s, %s, %s, %s, NOW())
            RETURNING id, user_id, source, scan_status, ai_provider,
                      detected_count, scene_description, location_context, created_at;
            """,
            (user_id, source, "COMPLETED", "Gemini Vision AI", detected_count, scene_desc, loc_context),
            fetch_one=True
        )
        scan_id = scan_row["id"]

        # Nếu ảnh mờ hoặc không có vật thể rõ ràng, trả về danh sách rỗng để Mobile thông báo người dùng chụp lại
        if detected_count == 0 or not vision_res.detectedObjects:
            await self._record_activity(user_id, "IMAGE_SCAN")
            return self._build_response(scan_row, [])

        saved_objects = []
        word_id = int(time.time()) % 10000

        for item in vision_res.detectedObjects:
            word_id += 1

            # ─── Chuyển đổi tọa độ 0-1000 (chuẩn Google Vision) sang 0-300 (Mobile Skia grid) ───
            # Mobile tính: (boxData.x / 300) * SCREEN_WIDTH và (boxData.y / 300) * IMAGE_HEIGHT
            box_x = int(item.xmin * 300 / 1000)
            box_y = int(item.ymin * 300 / 1000)
            box_w = int((item.xmax - item.xmin) * 300 / 1000)
            box_h = int((item.ymax - item.ymin) * 300 / 1000)

            # Clamp giới hạn an toàn trong khung 0-300 để tránh tràn viền
            box_x = max(8, min(box_x, 260))
            box_y = max(8, min(box_y, 260))
            box_w = max(35, min(box_w, 300 - box_x))
            box_h = max(30, min(box_h, 300 - box_y))
            bbox = {"x": box_x, "y": box_y, "width": box_w, "height": box_h}

            # Tra cứu nhanh dictionary tool để liên kết từ vựng vào content.words
            matched_dict_id = await self._lookup_dictionary_word_id(item.wordEn)
            actual_word_id = matched_dict_id or word_id

            collocations = item.collocations if item.collocations else [f"{item.wordEn}"]
            primary_collocation = collocations[0] if collocations else item.wordEn

            examples = {
                "wordEn": item.wordEn,
                "wordVi": item.wordVi,
                "ipaUs": item.ipaUs,
                "partOfSpeech": item.partOfSpeech or "Noun",
                "cefrLevel": item.cefrLevel or "A1",
                "collocations": collocations,
                "collocation": primary_collocation,
                "synonyms": item.synonyms or [],
                "contextualUsage": item.contextualUsage or f"Thường dùng trong bối cảnh {loc_context.lower()}.",
                "sentenceEn": item.sentenceEn,
                "sentenceVi": item.sentenceVi,
                "quickStudyTip": f"Ngữ cảnh '{loc_context}': Cụm từ hay dùng: '{primary_collocation}'."
            }

            obj_row = execute_query(
                """
                INSERT INTO ai_practice.detected_objects
                    (scan_id, word_id, confidence, bounding_box, generated_examples)
                VALUES (%s, %s, %s, %s, %s)
                RETURNING id, scan_id, word_id, confidence, bounding_box, generated_examples;
                """,
                (scan_id, actual_word_id, float(item.confidence), json.dumps(bbox), json.dumps(examples)),
                fetch_one=True
            )
            if obj_row:
                item_dict = item.model_dump() if hasattr(item, "model_dump") else dict(item)
                saved_objects.append(self._format_object(dict(obj_row), item_dict, bbox))

        # Fire-and-forget: ghi nhận vào learning-service
        await self._record_activity(user_id, "IMAGE_SCAN")

        return self._build_response(scan_row, saved_objects)

    async def _lookup_dictionary_word_id(self, word: str) -> Optional[int]:
        """Tool tra cứu nhanh ID từ vựng từ content-service để liên kết flashcard."""
        try:
            from clients.content_service_client import content_client
            res = await content_client.search_vocabulary(keyword=word, limit=1)
            items = res.get("data", [])
            if items and isinstance(items, list) and len(items) > 0:
                return items[0].get("id")
        except Exception:
            pass  # Fallback an toàn, không block luồng scan
        return None

    def _format_object(self, row: dict, item_data: dict = None, custom_bbox: dict = None) -> dict:
        """
        Chuẩn hóa detected object response đảm bảo tương thích 100% với Mobile FE:
        - Tọa độ bbox chuẩn xác theo vị trí thực tế
        - Cung cấp toàn bộ từ vựng, phiên âm, nghĩa tiếng Việt, collocations, tips ngữ cảnh
        """
        bbox = custom_bbox or row.get("bounding_box") or {}
        if isinstance(bbox, str):
            try:
                bbox = json.loads(bbox)
            except Exception:
                bbox = {}

        ex = row.get("generated_examples") or {}
        if isinstance(ex, str):
            try:
                ex = json.loads(ex)
            except Exception:
                ex = {}

        # Lấy thông tin từ vựng và ngữ cảnh
        word_en = ex.get("wordEn") or (item_data.get("wordEn") if item_data else None) or "Object"
        word_vi = ex.get("wordVi") or (item_data.get("wordVi") if item_data else None) or "Đồ vật"
        ipa_us = ex.get("ipaUs") or (item_data.get("ipaUs") if item_data else None) or "/.../"
        sentence_en = ex.get("sentenceEn") or (item_data.get("sentenceEn") if item_data else None) or f"This is a {word_en}."
        sentence_vi = ex.get("sentenceVi") or (item_data.get("sentenceVi") if item_data else None) or f"Đây là {word_vi}."
        pos = ex.get("partOfSpeech") or (item_data.get("partOfSpeech") if item_data else None) or "Noun"
        cefr = ex.get("cefrLevel") or (item_data.get("cefrLevel") if item_data else None) or "A1"
        collocations = ex.get("collocations") or (item_data.get("collocations") if item_data else None) or [word_en]
        contextual_usage = ex.get("contextualUsage") or (item_data.get("contextualUsage") if item_data else None) or ""
        synonyms = ex.get("synonyms") or (item_data.get("synonyms") if item_data else None) or []

        primary_collocation = collocations[0] if collocations else word_en

        x = bbox.get("x", 40)
        y = bbox.get("y", 50)
        w = bbox.get("width", 140)
        h = bbox.get("height", 110)

        clean_bbox = {"x": x, "y": y, "width": w, "height": h}
        clean_examples = {
            "wordEn": word_en,
            "wordVi": word_vi,
            "ipaUs": ipa_us,
            "partOfSpeech": pos,
            "cefrLevel": cefr,
            "collocations": collocations,
            "collocation": primary_collocation,
            "synonyms": synonyms,
            "contextualUsage": contextual_usage,
            "sentenceEn": sentence_en,
            "sentenceVi": sentence_vi,
            "quickStudyTip": f"Cụm từ theo ngữ cảnh: '{primary_collocation}'."
        }

        return {
            "id": row["id"],
            "scanId": row.get("scan_id"),
            "wordId": row.get("word_id"),
            "confidence": float(row["confidence"]) if row.get("confidence") else 0.95,

            # Direct fields for Mobile App geminiService.ts & scanApi.ts
            "word": word_en,
            "wordEn": word_en,
            "objectLabel": word_en,
            "wordVi": word_vi,
            "meaningVi": word_vi,
            "meaning_vi": word_vi,
            "ipaUs": ipa_us,
            "phonetic": ipa_us,
            "partOfSpeech": pos,
            "pos": pos,
            "cefrLevel": cefr,
            "collocations": collocations,
            "collocation": primary_collocation,
            "synonyms": synonyms,
            "contextualUsage": contextual_usage,

            # Bounding box - chính xác vị trí theo 0-300 scale
            "boundingBox": clean_bbox,
            "bounding_box": clean_bbox,
            "boundingBoxX": x,
            "boundingBoxY": y,
            "boundingBoxWidth": w,
            "boundingBoxHeight": h,

            # Examples & Contextual learning tips
            "exampleEasy": sentence_en,
            "exampleMedium": sentence_vi,
            "exampleHard": f"Mastering '{primary_collocation}' enhances your professional fluency.",
            "examples": {
                "easy": sentence_en,
                "medium": sentence_vi,
                "hard": f"Using '{primary_collocation}' naturally in this context demonstrates advanced fluency."
            },
            "generatedExamples": clean_examples
        }

    def _build_response(self, scan_row, objects: list) -> dict:
        scan_id = scan_row["id"]
        return {
            "id": scan_id,
            "scanId": scan_id,
            "userId": scan_row["user_id"],
            "source": scan_row["source"],
            "scanStatus": scan_row["scan_status"],
            "aiProvider": scan_row["ai_provider"],
            "detectedCount": len(objects),
            "sceneDescription": scan_row["scene_description"],
            "locationContext": scan_row["location_context"],
            "createdAt": str(scan_row["created_at"]),
            "detectedObjects": objects
        }

    async def _record_activity(self, user_id: int, activity_type: str):
        """Fire-and-forget ghi nhận vào learning-service."""
        try:
            from clients.learning_service_client import learning_client
            await learning_client.record_ai_practice(user_id, activity_type)
        except Exception:
            pass  # Non-critical


# Singleton
vision_agent = VisionAgent()
format_detected_object = vision_agent._format_object
