"""
middleware/auth_middleware.py — JWT verification middleware (Phase 4).

Đọc header X-User-Id và X-User-Role được inject bởi API Gateway.
Nếu không có header (gọi trực tiếp internal), dùng userId từ query param (backward compat).

Phase 4: Validate role ADMIN cho các endpoint /admin/**
"""

import logging
from typing import Optional
from fastapi import Request, HTTPException, status

logger = logging.getLogger(__name__)


async def get_current_user_id(
    request: Request,
    userId: Optional[int] = None
) -> int:
    """
    Lấy userId theo thứ tự ưu tiên:
    1. Header X-User-Id (inject bởi Gateway sau khi verify JWT)
    2. Query param userId (backward compat — sẽ deprecated ở v3)
    3. Default 1 (dev/test only)
    """
    # 1. Header từ Gateway (production)
    gateway_user_id = request.headers.get("X-User-Id")
    if gateway_user_id:
        try:
            return int(gateway_user_id)
        except ValueError:
            logger.warning(f"⚠️ Invalid X-User-Id header: {gateway_user_id}")

    # 2. Query param (backward compat)
    if userId is not None:
        return userId

    # 3. Default (dev mode)
    return 1


async def require_admin_role(request: Request) -> None:
    """
    Kiểm tra role ADMIN từ Gateway header.
    Gọi trong các endpoint /admin/**.
    Phase 4: Bật khi Gateway đã cấu hình forward X-User-Role.
    """
    user_role = request.headers.get("X-User-Role", "").upper()

    # Skip nếu không có header (internal call hoặc dev mode)
    if not user_role:
        logger.debug("⚠️ X-User-Role header missing — skipping role check (dev mode or internal)")
        return

    if user_role != "ADMIN":
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Chỉ Admin mới có quyền truy cập tính năng này."
        )
