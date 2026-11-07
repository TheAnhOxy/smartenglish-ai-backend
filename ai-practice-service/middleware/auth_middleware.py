"""JWT-backed identity dependencies for AI Practice endpoints."""

from dataclasses import dataclass
from typing import Optional
from fastapi import Depends, Header, HTTPException, status
from jose import JWTError, jwt

from config import config


@dataclass(frozen=True)
class CurrentIdentity:
    user_id: int
    role: str
    plan: str

    @property
    def is_admin(self) -> bool:
        return self.role == "ADMIN"

    @property
    def is_premium(self) -> bool:
        return self.plan not in {"", "FREE", "BASIC", "STARTER"}


async def get_current_identity(
    authorization: Optional[str] = Header(default=None, alias="Authorization"),
) -> CurrentIdentity:
    if not authorization or not authorization.startswith("Bearer "):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Yêu cầu đăng nhập")
    token = authorization[7:].strip()
    try:
        claims = jwt.decode(token, config.JWT_SECRET, algorithms=["HS256", "HS384", "HS512"])
        return CurrentIdentity(
            user_id=int(claims["sub"]),
            role=str(claims.get("role", "STUDENT")).upper(),
            plan=str(claims.get("plan", "FREE")).upper(),
        )
    except (JWTError, KeyError, TypeError, ValueError):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Phiên đăng nhập không hợp lệ hoặc đã hết hạn",
        )


async def require_admin_role(
    identity: CurrentIdentity = Depends(get_current_identity),
) -> CurrentIdentity:
    if not identity.is_admin:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Chỉ Admin mới có quyền truy cập")
    return identity
