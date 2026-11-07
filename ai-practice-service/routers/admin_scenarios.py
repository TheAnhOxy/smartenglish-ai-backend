"""
admin_scenarios.py — Router quản lý kịch bản Roleplay dành cho Admin FE.

Ánh xạ 1-1 với Java AdminSpeakingScenarioController:
  GET    /ai-practice/admin/scenarios              → Danh sách (phân trang, filter)
  GET    /ai-practice/admin/scenarios/{id}         → Chi tiết kịch bản
  POST   /ai-practice/admin/scenarios              → Tạo kịch bản mới (thủ công)
  PUT    /ai-practice/admin/scenarios/{id}         → Cập nhật kịch bản
  DELETE /ai-practice/admin/scenarios/{id}         → Xóa kịch bản
  POST   /ai-practice/admin/scenarios/generate-ai  → AI tự sinh kịch bản

Alias path /admin/speaking/scenarios cũng được giữ (Java có dual mapping).

Response envelope: { "status": ..., "message": "...", "data": ... }
camelCase toàn bộ để Mobile/Admin FE không cần sửa.
"""

import logging
import math
from typing import Optional, List
from fastapi import APIRouter, Depends, Query, Path, HTTPException, status
from pydantic import BaseModel, Field

from database import execute_query
from agents.scenario_generator_agent import scenario_generator_agent
from middleware.auth_middleware import require_admin_role

logger = logging.getLogger(__name__)

# Hai prefix để tương thích với dual-mapping của Java
router = APIRouter(
    tags=["Admin Speaking Scenario Management"],
    dependencies=[Depends(require_admin_role)],
)


# ---------------------------------------------------------------------------
# Pydantic Request Models
# ---------------------------------------------------------------------------

class RoleplayScenarioRequest(BaseModel):
    """Request body cho tạo/cập nhật kịch bản thủ công."""
    titleEn: Optional[str] = Field(None, description="Tiêu đề tiếng Anh")
    titleVi: Optional[str] = Field(None, description="Tiêu đề tiếng Việt")
    descriptionEn: Optional[str] = Field(None, description="Mô tả tiếng Anh")
    descriptionVi: Optional[str] = Field(None, description="Mô tả tiếng Việt")
    aiPersona: Optional[str] = Field(None, description="Tên và vai trò của AI persona")
    openingLine: Optional[str] = Field(None, description="Câu chào mở đầu của AI persona")
    systemPrompt: Optional[str] = Field(None, description="Hướng dẫn đầy đủ cho AI persona")
    cefrLevel: str = Field("A1", description="Trình độ CEFR: A1, A2, B1, B2, C1, C2")
    isPremium: bool = Field(default=False, description="Kịch bản Premium hay không")
    isPublished: bool = Field(default=True, description="Đã xuất bản kịch bản hay chưa")
    category: Optional[str] = Field("Giao tiếp", description="Danh mục kịch bản")
    imageUrl: Optional[str] = Field(None, description="URL ảnh minh họa kịch bản")
    partnerName: Optional[str] = Field(None, description="Tên bạn trò chuyện")
    partnerAvatarUrl: Optional[str] = Field(None, description="Ảnh đại diện bạn trò chuyện")
    partnerRole: Optional[str] = Field(None, description="Vai trò bạn trò chuyện")
    suggestedKeywords: Optional[List[str]] = Field(default_factory=list, description="Từ khóa gợi ý")
    userGuideText: Optional[str] = Field(None, description="Hướng dẫn luyện tập")
    defaultVoice: Optional[str] = Field("us_harper", description="Giọng đọc mặc định")
    defaultSpeed: Optional[str] = Field("normal", description="Tốc độ mặc định")
    allowAutoEnd: bool = Field(default=True, description="Tự động kết thúc")


class AiGenerateScenarioRequest(BaseModel):
    """Request body cho tự động sinh kịch bản bằng AI."""
    topic: str = Field(..., description="Chủ đề kịch bản. Ví dụ: 'Hotel Check-in', 'Job Interview'")
    cefrLevel: str = Field(..., description="Trình độ CEFR: A1, A2, B1, B2, C1, C2")
    isPremium: bool = Field(default=False, description="Sinh kịch bản Premium hay không")


# ---------------------------------------------------------------------------
# Helper: chuyển DB row → camelCase dict đầy đủ cho Frontend Admin
# ---------------------------------------------------------------------------

def _row_to_scenario(row: dict) -> dict:
    """Chuyển row từ DB (snake_case) sang camelCase cho response chuẩn xác với UI."""
    if not row:
        return {}

    title_en = row.get("title_en") or row.get("ai_persona") or "Untitled Scenario"
    title_vi = row.get("title_vi") or title_en
    desc_en = row.get("description_en") or row.get("system_prompt") or "Chưa có mô tả ngắn."
    desc_vi = row.get("description_vi") or desc_en

    keywords = row.get("suggested_keywords")
    if isinstance(keywords, str):
        try:
            import json
            keywords = json.loads(keywords)
        except Exception:
            keywords = [k.strip() for k in keywords.strip("{}[]").split(",") if k.strip()]
    elif not isinstance(keywords, list):
        keywords = []

    return {
        "id": row.get("id"),
        "titleEn": title_en,
        "titleVi": title_vi,
        "descriptionEn": desc_en,
        "descriptionVi": desc_vi,
        "aiPersona": row.get("ai_persona") or title_en,
        "openingLine": row.get("opening_line") or "Hello, nice to meet you!",
        "systemPrompt": row.get("system_prompt") or "",
        "cefrLevel": row.get("cefr_level") or "A1",
        "isPremium": bool(row.get("is_premium", False)),
        "isPublished": bool(row.get("is_published", True)),
        "category": row.get("category") or "Giao tiếp",
        "imageUrl": row.get("image_url") or "https://images.unsplash.com/photo-1522071820081-009f0129c71c?w=600&auto=format&fit=crop&q=80",
        "partnerName": row.get("partner_name") or row.get("ai_persona") or "Patricia",
        "partnerAvatarUrl": row.get("partner_avatar_url") or "https://images.unsplash.com/photo-1544005313-94ddf0286df2?w=150&auto=format&fit=crop&q=80",
        "partnerRole": row.get("partner_role") or "Conversation Partner",
        "suggestedKeywords": keywords,
        "userGuideText": row.get("user_guide_text") or "Lắng nghe, sau đó nhấn vào micro để trả lời.",
        "defaultVoice": row.get("default_voice") or "us_harper",
        "defaultSpeed": row.get("default_speed") or "normal",
        "allowAutoEnd": bool(row.get("allow_auto_end", True)),
        "deletedAt": str(row["deleted_at"]) if row.get("deleted_at") else None,
        "createdAt": str(row["created_at"]) if row.get("created_at") else None,
        "updatedAt": str(row["updated_at"]) if row.get("updated_at") else None,
    }


# ---------------------------------------------------------------------------
# GET /scenarios — Danh sách có phân trang + filter
# ---------------------------------------------------------------------------

@router.get("/ai-practice/admin/scenarios")
@router.get("/admin/speaking/scenarios")  # Alias để giữ tương thích Java dual mapping
def get_scenarios(
    page: int = Query(0, ge=0, description="Trang (0-indexed)"),
    size: int = Query(10, ge=1, le=100, description="Số lượng mỗi trang"),
    cefrLevel: Optional[str] = Query(None, description="Lọc theo CEFR level"),
    category: Optional[str] = Query(None, description="Lọc theo danh mục"),
    search: Optional[str] = Query(None, description="Tìm kiếm theo kịch bản, nhân vật hoặc nội dung"),
    trash: bool = Query(False, description="Xem danh sách trong thùng rác"),
):
    """Lấy danh sách kịch bản luyện nói có phân trang, lọc theo level, category và từ khóa."""
    logger.info(f"📋 [Admin] Get scenarios: page={page} size={size} cefr={cefrLevel} category={category} search={search}")

    # Build WHERE clause
    where_clauses = []
    params = []

    if trash:
        where_clauses.append("deleted_at IS NOT NULL")
    else:
        where_clauses.append("deleted_at IS NULL")

    if cefrLevel and cefrLevel.upper() not in ("ALL", "TẤT CẢ TRÌNH ĐỘ"):
        where_clauses.append("cefr_level = %s")
        params.append(cefrLevel)
    if category and category.upper() not in ("ALL", "TẤT CẢ CHỦ ĐỀ", "TẤT CẢ PHÂN LOẠI"):
        where_clauses.append("category = %s")
        params.append(category)
    if search:
        where_clauses.append("(title_en ILIKE %s OR title_vi ILIKE %s OR ai_persona ILIKE %s OR system_prompt ILIKE %s)")
        params.extend([f"%{search}%", f"%{search}%", f"%{search}%", f"%{search}%"])

    where_sql = f"WHERE {' AND '.join(where_clauses)}" if where_clauses else ""
    offset = page * size

    # Count total
    count_row = execute_query(
        f"SELECT COUNT(*) as total FROM ai_practice.roleplay_scenarios {where_sql};",
        tuple(params) if params else None,
        fetch_one=True
    )
    total_elements = count_row["total"] if count_row else 0
    total_pages = math.ceil(total_elements / size) if total_elements > 0 else 0

    # Fetch page — Lấy toàn bộ các cột từ bảng roleplay_scenarios
    rows = execute_query(
        f"""
        SELECT *
        FROM ai_practice.roleplay_scenarios
        {where_sql}
        ORDER BY id ASC
        LIMIT %s OFFSET %s;
        """,
        tuple(params + [size, offset]),
        fetch_all=True
    ) or []

    content = [_row_to_scenario(dict(row)) for row in rows]

    # Trả về cùng cấu trúc Page<T> như Java Spring Data
    return {
        "status": 200,
        "message": "Lấy danh sách kịch bản luyện nói thành công",
        "data": {
            "content": content,
            "page": page,
            "size": size,
            "totalElements": total_elements,
            "totalPages": total_pages,
            "first": page == 0,
            "last": page >= total_pages - 1
        }
    }


# ---------------------------------------------------------------------------
# GET /scenarios/trash/count — Số lượng kịch bản trong thùng rác
# ---------------------------------------------------------------------------

@router.get("/ai-practice/admin/scenarios/trash/count")
@router.get("/admin/speaking/scenarios/trash/count")
def get_scenario_trash_count():
    """Lấy số lượng kịch bản trong thùng rác."""
    count_row = execute_query(
        "SELECT COUNT(*) as total FROM ai_practice.roleplay_scenarios WHERE deleted_at IS NOT NULL;",
        fetch_one=True
    )
    return {
        "status": 200,
        "message": "Lấy số lượng kịch bản trong thùng rác thành công",
        "data": count_row["total"] if count_row else 0
    }


# ---------------------------------------------------------------------------
# GET /scenarios/{id} — Chi tiết kịch bản
# ---------------------------------------------------------------------------

@router.get("/ai-practice/admin/scenarios/{id}")
@router.get("/admin/speaking/scenarios/{id}")
def get_scenario_by_id(id: int = Path(..., description="ID của kịch bản")):
    """Lấy thông tin chi tiết một kịch bản luyện nói."""
    logger.info(f"📋 [Admin] Get scenario by id={id}")

    row = execute_query(
        "SELECT * FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (id,),
        fetch_one=True
    )

    if not row:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Không tìm thấy kịch bản với ID: {id}"
        )

    return {
        "status": 200,
        "message": "Lấy chi tiết kịch bản thành công",
        "data": _row_to_scenario(dict(row))
    }


# ---------------------------------------------------------------------------
# POST /scenarios — Tạo kịch bản mới thủ công
# ---------------------------------------------------------------------------

@router.post("/ai-practice/admin/scenarios", status_code=status.HTTP_201_CREATED)
@router.post("/admin/speaking/scenarios", status_code=status.HTTP_201_CREATED)
def create_scenario(request: RoleplayScenarioRequest):
    """Tạo mới kịch bản luyện nói / đàm thoại AI Roleplay."""
    title_en = request.titleEn or request.aiPersona or "New Scenario"
    title_vi = request.titleVi or title_en
    desc_en = request.descriptionEn or request.systemPrompt or ""
    desc_vi = request.descriptionVi or desc_en
    ai_persona = request.aiPersona or request.partnerName or title_en
    partner_name = request.partnerName or ai_persona

    logger.info(f"➕ [Admin] Create scenario: title='{title_en}' cefr='{request.cefrLevel}'")

    row = execute_query(
        """
        INSERT INTO ai_practice.roleplay_scenarios (
            title_en, title_vi, description_en, description_vi,
            ai_persona, opening_line, system_prompt, cefr_level,
            is_premium, is_published, category, image_url,
            partner_name, partner_avatar_url, partner_role,
            suggested_keywords, user_guide_text, default_voice,
            default_speed, allow_auto_end, created_at, updated_at
        ) VALUES (
            %s, %s, %s, %s,
            %s, %s, %s, %s,
            %s, %s, %s, %s,
            %s, %s, %s,
            %s, %s, %s,
            %s, %s, NOW(), NOW()
        )
        RETURNING *;
        """,
        (
            title_en,
            title_vi,
            desc_en,
            desc_vi,
            ai_persona,
            request.openingLine or "Hello! Nice to meet you.",
            request.systemPrompt or "",
            request.cefrLevel or "A1",
            request.isPremium,
            request.isPublished,
            request.category or "Giao tiếp",
            request.imageUrl,
            partner_name,
            request.partnerAvatarUrl,
            request.partnerRole,
            request.suggestedKeywords or [],
            request.userGuideText,
            request.defaultVoice or "us_harper",
            request.defaultSpeed or "normal",
            request.allowAutoEnd,
        ),
        fetch_one=True
    )

    if not row:
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="Không thể tạo kịch bản. Vui lòng thử lại."
        )

    return {
        "status": 201,
        "message": "Tạo kịch bản luyện nói thành công",
        "data": _row_to_scenario(dict(row))
    }


# ---------------------------------------------------------------------------
# PUT /scenarios/{id} — Cập nhật kịch bản
# ---------------------------------------------------------------------------

@router.put("/ai-practice/admin/scenarios/{id}")
@router.put("/admin/speaking/scenarios/{id}")
def update_scenario(
    request: RoleplayScenarioRequest,
    id: int = Path(..., description="ID của kịch bản cần cập nhật")
):
    """Cập nhật thông tin kịch bản luyện nói."""
    logger.info(f"✏️ [Admin] Update scenario id={id}")

    # Kiểm tra tồn tại
    existing = execute_query(
        "SELECT id FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (id,),
        fetch_one=True
    )
    if not existing:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Không tìm thấy kịch bản với ID: {id}"
        )

    title_en = request.titleEn or request.aiPersona or "Updated Scenario"
    title_vi = request.titleVi or title_en
    desc_en = request.descriptionEn or request.systemPrompt or ""
    desc_vi = request.descriptionVi or desc_en
    ai_persona = request.aiPersona or request.partnerName or title_en
    partner_name = request.partnerName or ai_persona

    row = execute_query(
        """
        UPDATE ai_practice.roleplay_scenarios
        SET
            title_en = %s,
            title_vi = %s,
            description_en = %s,
            description_vi = %s,
            ai_persona = %s,
            opening_line = %s,
            system_prompt = %s,
            cefr_level = %s,
            is_premium = %s,
            is_published = %s,
            category = %s,
            image_url = %s,
            partner_name = %s,
            partner_avatar_url = %s,
            partner_role = %s,
            suggested_keywords = %s,
            user_guide_text = %s,
            default_voice = %s,
            default_speed = %s,
            allow_auto_end = %s,
            updated_at = NOW()
        WHERE id = %s
        RETURNING *;
        """,
        (
            title_en,
            title_vi,
            desc_en,
            desc_vi,
            ai_persona,
            request.openingLine,
            request.systemPrompt,
            request.cefrLevel,
            request.isPremium,
            request.isPublished,
            request.category,
            request.imageUrl,
            partner_name,
            request.partnerAvatarUrl,
            request.partnerRole,
            request.suggestedKeywords or [],
            request.userGuideText,
            request.defaultVoice,
            request.defaultSpeed,
            request.allowAutoEnd,
            id
        ),
        fetch_one=True
    )

    return {
        "status": 200,
        "message": "Cập nhật kịch bản thành công",
        "data": _row_to_scenario(dict(row))
    }


# ---------------------------------------------------------------------------
# DELETE /scenarios/{id} — Xóa kịch bản
# ---------------------------------------------------------------------------

@router.delete("/ai-practice/admin/scenarios/{id}")
@router.delete("/admin/speaking/scenarios/{id}")
def delete_scenario(id: int = Path(..., description="ID của kịch bản cần xóa")):
    """Xóa kịch bản luyện nói."""
    logger.info(f"🗑️ [Admin] Delete scenario id={id}")

    existing = execute_query(
        "SELECT id FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (id,),
        fetch_one=True
    )
    if not existing:
        raise HTTPException(
            status_code=status.HTTP_404_NOT_FOUND,
            detail=f"Không tìm thấy kịch bản với ID: {id}"
        )

    execute_query(
        "UPDATE ai_practice.roleplay_scenarios SET deleted_at = NOW() WHERE id = %s;",
        (id,)
    )

    return {
        "status": 200,
        "message": "Đã chuyển kịch bản vào thùng rác thành công",
        "data": True
    }


# ---------------------------------------------------------------------------
# PATCH /scenarios/{id}/restore — Khôi phục kịch bản từ thùng rác
# ---------------------------------------------------------------------------

@router.patch("/ai-practice/admin/scenarios/{id}/restore")
@router.patch("/admin/speaking/scenarios/{id}/restore")
def restore_scenario(id: int = Path(..., description="ID của kịch bản cần khôi phục")):
    """Khôi phục kịch bản từ thùng rác."""
    logger.info(f"♻️ [Admin] Restore scenario id={id}")
    execute_query(
        "UPDATE ai_practice.roleplay_scenarios SET deleted_at = NULL WHERE id = %s;",
        (id,)
    )
    return {
        "status": 200,
        "message": "Khôi phục kịch bản thành công",
        "data": True
    }


# ---------------------------------------------------------------------------
# DELETE /scenarios/{id}/permanent — Xóa vĩnh viễn kịch bản
# ---------------------------------------------------------------------------

@router.delete("/ai-practice/admin/scenarios/{id}/permanent")
@router.delete("/admin/speaking/scenarios/{id}/permanent")
def permanent_delete_scenario(id: int = Path(..., description="ID của kịch bản cần xóa vĩnh viễn")):
    """Xóa vĩnh viễn kịch bản khỏi CSDL."""
    logger.info(f"💥 [Admin] Permanent delete scenario id={id}")
    execute_query(
        "DELETE FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (id,)
    )
    return {
        "status": 200,
        "message": "Xóa vĩnh viễn kịch bản thành công",
        "data": True
    }


# ---------------------------------------------------------------------------
# POST /scenarios/generate-ai — AI tự sinh kịch bản
# QUAN TRỌNG: route này phải khai báo TRƯỚC /{id} để tránh xung đột path
# ---------------------------------------------------------------------------

@router.post("/ai-practice/admin/scenarios/generate-ai")
@router.post("/admin/speaking/scenarios/generate-ai")
def generate_scenario_with_ai(request: AiGenerateScenarioRequest):
    """
    Trợ lý AI Gemini tự động sinh kịch bản hội thoại đầy đủ theo chủ đề.
    Sử dụng Gemini structured output — đảm bảo JSON hợp lệ 100%.
    """
    logger.info(f"🤖 [Admin] AI Generate scenario: topic='{request.topic}' cefr='{request.cefrLevel}'")

    generated = scenario_generator_agent.run(
        topic=request.topic,
        cefr_level=request.cefrLevel,
        is_premium=request.isPremium
    )

    if not generated:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Dịch vụ AI tạm thời không khả dụng. Vui lòng thử lại sau."
        )

    return {
        "status": 200,
        "message": "Trợ lý AI đã tạo kịch bản thành công",
        "data": generated
    }
