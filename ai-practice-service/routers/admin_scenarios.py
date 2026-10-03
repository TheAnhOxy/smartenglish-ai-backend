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
from fastapi import APIRouter, Query, Path, HTTPException, status
from pydantic import BaseModel, Field

from database import execute_query
from agents.scenario_generator_agent import scenario_generator_agent

logger = logging.getLogger(__name__)

# Hai prefix để tương thích với dual-mapping của Java
router = APIRouter(tags=["Admin Speaking Scenario Management"])


# ---------------------------------------------------------------------------
# Pydantic Request Models
# ---------------------------------------------------------------------------

class RoleplayScenarioRequest(BaseModel):
    """Request body cho tạo/cập nhật kịch bản thủ công."""
    aiPersona: str = Field(..., description="Tên và vai trò của AI persona")
    openingLine: str = Field(..., description="Câu chào mở đầu của AI persona")
    systemPrompt: str = Field(..., description="Hướng dẫn đầy đủ cho AI persona")
    cefrLevel: str = Field(..., description="Trình độ CEFR: A1, A2, B1, B2, C1, C2")
    isPremium: bool = Field(default=False, description="Kịch bản Premium hay không")
    category: Optional[str] = Field(None, description="Danh mục kịch bản")


class AiGenerateScenarioRequest(BaseModel):
    """Request body cho tự động sinh kịch bản bằng AI."""
    topic: str = Field(..., description="Chủ đề kịch bản. Ví dụ: 'Hotel Check-in', 'Job Interview'")
    cefrLevel: str = Field(..., description="Trình độ CEFR: A1, A2, B1, B2, C1, C2")
    isPremium: bool = Field(default=False, description="Sinh kịch bản Premium hay không")


# ---------------------------------------------------------------------------
# Helper: chuyển DB row → camelCase dict
# ---------------------------------------------------------------------------

def _row_to_scenario(row: dict) -> dict:
    """Chuyển row từ DB (snake_case) sang camelCase cho response."""
    if not row:
        return {}
    return {
        "id": row.get("id"),
        "aiPersona": row.get("ai_persona"),
        "openingLine": row.get("opening_line"),
        "systemPrompt": row.get("system_prompt"),
        "cefrLevel": row.get("cefr_level"),
        "isPremium": bool(row.get("is_premium", False)),
        "category": row.get("category"),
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
    search: Optional[str] = Query(None, description="Tìm kiếm theo aiPersona hoặc systemPrompt"),
):
    """Lấy danh sách kịch bản luyện nói có phân trang, lọc theo level, category và từ khóa."""
    logger.info(f"📋 [Admin] Get scenarios: page={page} size={size} cefr={cefrLevel} category={category} search={search}")

    # Build WHERE clause
    where_clauses = []
    params = []

    if cefrLevel:
        where_clauses.append("cefr_level = %s")
        params.append(cefrLevel)
    if category:
        where_clauses.append("category = %s")
        params.append(category)
    if search:
        where_clauses.append("(ai_persona ILIKE %s OR system_prompt ILIKE %s)")
        params.extend([f"%{search}%", f"%{search}%"])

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

    # Fetch page
    rows = execute_query(
        f"""
        SELECT id, ai_persona, opening_line, system_prompt, cefr_level, is_premium, category, created_at, updated_at
        FROM ai_practice.roleplay_scenarios
        {where_sql}
        ORDER BY id DESC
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
    logger.info(f"➕ [Admin] Create scenario: persona='{request.aiPersona}' cefr='{request.cefrLevel}'")

    row = execute_query(
        """
        INSERT INTO ai_practice.roleplay_scenarios
            (ai_persona, opening_line, system_prompt, cefr_level, is_premium, category, created_at, updated_at)
        VALUES (%s, %s, %s, %s, %s, %s, NOW(), NOW())
        RETURNING *;
        """,
        (
            request.aiPersona,
            request.openingLine,
            request.systemPrompt,
            request.cefrLevel,
            request.isPremium,
            request.category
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

    row = execute_query(
        """
        UPDATE ai_practice.roleplay_scenarios
        SET ai_persona = %s, opening_line = %s, system_prompt = %s,
            cefr_level = %s, is_premium = %s, category = %s, updated_at = NOW()
        WHERE id = %s
        RETURNING *;
        """,
        (
            request.aiPersona,
            request.openingLine,
            request.systemPrompt,
            request.cefrLevel,
            request.isPremium,
            request.category,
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
        "DELETE FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (id,)
    )

    return {
        "status": 200,
        "message": "Xóa kịch bản thành công",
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
