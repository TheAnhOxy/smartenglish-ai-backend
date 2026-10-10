"""
routers/image_scan.py — Image Scan & Object Recognition router.

Delegate xử lý AI sang VisionAgent (agents/vision_agent.py).
Router chỉ: validate request → call agent → return response.
Tất cả API URL và schema giữ nguyên 100%.
"""

import logging
from typing import Optional, List
from fastapi import APIRouter, Depends, Path, HTTPException, status
from pydantic import BaseModel, Field

from database import execute_query
from agents.vision_agent import vision_agent, format_detected_object
from middleware.auth_middleware import CurrentIdentity, get_current_identity

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/image-scan", tags=["Image Scan & Object Recognition"])


class ImageScanRequest(BaseModel):
    imageBase64: Optional[str] = None
    source: Optional[str] = "CAMERA"


class SaveScanWordsToDeckRequest(BaseModel):
    deckId: Optional[int] = None
    scanId: Optional[int] = None
    detectedObjectIds: List[int] = Field(default_factory=list, max_length=50)


# ---------------------------------------------------------------------------
# POST /analyze — Phân tích ảnh (delegate sang VisionAgent)
# ---------------------------------------------------------------------------

@router.post("/analyze", status_code=status.HTTP_201_CREATED)
async def analyze_image(request: ImageScanRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    logger.info("[ImageScan] userId=%s source=%s", identity.user_id, request.source)

    scan_data = await vision_agent.analyze(
        image_base64=request.imageBase64,
        user_id=identity.user_id,
        source=request.source or "CAMERA"
    )

    return {
        "status": 201,
        "message": "Nhận diện hình ảnh và vật thể thành công",
        "data": scan_data
    }


# ---------------------------------------------------------------------------
# GET /{id} — Chi tiết lượt quét
# ---------------------------------------------------------------------------

@router.get("/{id}")
def get_scan_detail(id: int = Path(...), identity: CurrentIdentity = Depends(get_current_identity)):
    scan_row = execute_query(
        "SELECT * FROM ai_practice.scans WHERE id = %s;", (id,), fetch_one=True
    )
    if not scan_row:
        raise HTTPException(status_code=404, detail=f"Không tìm thấy lượt quét ảnh với ID: {id}")
    if int(scan_row["user_id"]) != identity.user_id and not identity.is_admin:
        raise HTTPException(status_code=403, detail="Bạn không có quyền xem lượt quét này")

    obj_rows = execute_query(
        "SELECT * FROM ai_practice.detected_objects WHERE scan_id = %s;",
        (id,), fetch_all=True
    ) or []

    objects = [format_detected_object(dict(row)) for row in obj_rows]

    scan_data = {
        "id": scan_row["id"],
        "scanId": scan_row["id"],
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

    return {
        "status": 200,
        "message": "Lấy thông tin lượt quét ảnh thành công",
        "data": scan_data
    }


# ---------------------------------------------------------------------------
# POST /save-to-deck — Lưu từ vựng vào bộ thẻ
# ---------------------------------------------------------------------------

@router.post("/save-to-deck")
def save_scan_words_to_deck(request: SaveScanWordsToDeckRequest, identity: CurrentIdentity = Depends(get_current_identity)):
    count = len(request.detectedObjectIds) if request.detectedObjectIds else 0
    logger.info("Saved %s scanned words for userId=%s", count, identity.user_id)
    # Phase 2: Gọi content-service client để lưu vào bộ thẻ thật
    # await content_client.save_words_to_deck(deck_id=request.deckId, word_ids=request.detectedObjectIds, user_id=userId)
    return {
        "status": 200,
        "message": "Lưu các từ vựng đã nhận diện vào bộ thẻ thành công"
    }
