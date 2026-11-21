"""
routers/image_scan.py — Image Scan & Object Recognition router.

Delegate xử lý AI sang VisionAgent (agents/vision_agent.py).
Router chỉ: validate request → call agent → return response.
Tất cả API URL và schema giữ nguyên 100%.
"""

import asyncio
import logging
from typing import Optional, List
from fastapi import APIRouter, Depends, Path, HTTPException, status
from pydantic import BaseModel, Field

from database import execute_query
from agents.vision_agent import vision_agent, format_detected_object
from middleware.auth_middleware import CurrentIdentity, get_current_identity
from services import redis_service

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/image-scan", tags=["Image Scan & Object Recognition"])

# Học viên miễn phí được quét 5 ảnh mỗi ngày (giờ Việt Nam); gói Premium không giới hạn.
FREE_DAILY_SCAN_LIMIT = 5


async def _scan_quota(identity: CurrentIdentity) -> dict:
    used = None if identity.is_premium else await redis_service.get_daily_scans(identity.user_id)
    return {
        "quota_used": used,
        "quota_limit": None if identity.is_premium else FREE_DAILY_SCAN_LIMIT,
        "is_premium": identity.is_premium,
    }


@router.get("/quota")
async def get_scan_quota(identity: CurrentIdentity = Depends(get_current_identity)):
    try:
        return {"status": 200, "message": "OK", "data": await _scan_quota(identity)}
    except Exception:
        raise HTTPException(503, "Không thể kiểm tra lượt quét ảnh. Vui lòng thử lại.")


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

    reservation = None
    if not identity.is_premium:
        try:
            reservation, _ = await redis_service.reserve_daily_scan(identity.user_id, FREE_DAILY_SCAN_LIMIT)
        except Exception:
            raise HTTPException(503, "Không thể kiểm tra lượt quét ảnh. Vui lòng thử lại.")
        if reservation is None:
            raise HTTPException(
                429,
                f"Bạn đã dùng hết {FREE_DAILY_SCAN_LIMIT} lượt quét ảnh miễn phí hôm nay. "
                "Nâng cấp Premium để quét không giới hạn.",
            )

    succeeded = False
    try:
        scan_data = await vision_agent.analyze(
            image_base64=request.imageBase64,
            user_id=identity.user_id,
            source=request.source or "CAMERA"
        )
        succeeded = True
    finally:
        # Quét lỗi (ảnh hỏng, AI quá thời gian...) thì trả lại lượt cho học viên
        if reservation and not succeeded:
            await asyncio.shield(redis_service.refund_daily_chat_message(reservation))

    return {
        "status": 201,
        "message": "Nhận diện hình ảnh và vật thể thành công",
        "data": {**scan_data, **(await _scan_quota(identity))}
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
