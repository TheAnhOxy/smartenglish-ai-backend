import logging
from typing import Optional, List, Dict, Any
from fastapi import APIRouter, Query, status
from pydantic import BaseModel

from database import execute_query
from services.gemini_service import gemini_service

logger = logging.getLogger(__name__)

router = APIRouter(prefix="/ai-practice/speaking", tags=["Speaking & AI Roleplay Practice"])

class PronunciationEvaluateRequest(BaseModel):
    sessionType: Optional[str] = "SINGLE_WORD"
    targetText: str
    targetIpa: Optional[str] = None
    audioBase64: Optional[str] = None

class RoleplayChatRequest(BaseModel):
    scenarioId: int
    userMessage: str
    userText: Optional[str] = None
    history: Optional[List[Dict[str, Any]]] = []
    isPremium: Optional[bool] = False

# In-memory daily counter keyed by user_id:YYYY-MM-DD
import datetime
_DAILY_CHAT_COUNTS = {}

def _get_daily_key(user_id: int) -> str:
    return f"{user_id}:{datetime.date.today().isoformat()}"

def _get_daily_chats(user_id: int) -> int:
    return _DAILY_CHAT_COUNTS.get(_get_daily_key(user_id), 0)

def _inc_daily_chats(user_id: int) -> int:
    key = _get_daily_key(user_id)
    _DAILY_CHAT_COUNTS[key] = _DAILY_CHAT_COUNTS.get(key, 0) + 1
    return _DAILY_CHAT_COUNTS[key]


@router.post("/pronunciation/evaluate", status_code=status.HTTP_201_CREATED)
def evaluate_pronunciation(request: PronunciationEvaluateRequest, userId: int = Query(1)):
    logger.info(f"🎙️ Evaluating pronunciation for userId: {userId}, targetText: {request.targetText}")

    # Simulated high precision AI speech assessment
    overall = 92.5
    accuracy = 94.0
    stress = 90.0
    intonation = 91.0
    fluency = 95.0

    feedback = [f"Phát âm của bạn rất tốt đối với từ/câu: '{request.targetText}'."]
    tips = ["Giữ vững ngữ điệu tự nhiên và nhấn đúng trọng âm chính."]

    res = {
        "userId": userId,
        "sessionType": request.sessionType,
        "targetText": request.targetText,
        "targetIpa": request.targetIpa or "/.../",
        "overallScore": overall,
        "accuracyScore": accuracy,
        "stressScore": stress,
        "intonationScore": intonation,
        "fluencyScore": fluency,
        "phonemeErrors": [],
        "errorFeedback": feedback,
        "nativeComparisonScore": 93.0,
        "improvementTips": tips
    }

    return {
        "status": 201,
        "message": "Chấm điểm kết quả phát âm thành công",
        "data": res
    }

@router.get("/roleplay/scenarios")
def get_roleplay_scenarios(cefrLevel: Optional[str] = None):
    query = "SELECT id, ai_persona, opening_line, system_prompt, cefr_level, is_premium FROM ai_practice.roleplay_scenarios"
    params = []
    if cefrLevel:
        query += " WHERE cefr_level = %s"
        params.append(cefrLevel)
    query += " ORDER BY id ASC;"

    rows = execute_query(query, tuple(params) if params else None, fetch_all=True) or []

    scenarios = []
    for row in rows:
        scenarios.append({
            "id": row["id"],
            "aiPersona": row["ai_persona"],
            "openingLine": row["opening_line"],
            "systemPrompt": row["system_prompt"],
            "cefrLevel": row["cefr_level"],
            "isPremium": row["is_premium"]
        })

    # Default fallback scenarios if database is empty
    if not scenarios:
        scenarios = [
            {
                "id": 1,
                "aiPersona": "Lễ tân khách sạn (Mr. David)",
                "openingLine": "Good afternoon, welcome to Grand Hotel! How can I assist you today?",
                "systemPrompt": "You are a polite hotel receptionist. Help the user check-in.",
                "cefrLevel": "B1",
                "isPremium": False
            },
            {
                "id": 2,
                "aiPersona": "Nhà tuyển dụng (Ms. Sarah)",
                "openingLine": "Hello, thank you for coming to this interview. Could you introduce yourself?",
                "systemPrompt": "You are a professional HR interviewer.",
                "cefrLevel": "B2",
                "isPremium": True
            }
        ]

    return {
        "status": 200,
        "message": "Lấy danh sách kịch bản AI Roleplay thành công",
        "data": scenarios
    }

@router.post("/roleplay/chat")
def chat_roleplay_turn(request: RoleplayChatRequest, userId: int = Query(1)):
    logger.info(f"🎭 [Roleplay] scenarioId={request.scenarioId} userId={userId}")

    is_premium = bool(request.isPremium)
    used_today = _get_daily_chats(userId)

    if not is_premium and used_today >= 20:
        logger.warning(f"UserId {userId} reached free daily limit of 20 chats")
        from fastapi import HTTPException
        raise HTTPException(
            status_code=status.HTTP_403_FORBIDDEN,
            detail="Bạn đã dùng hết 20 lượt chat AI luyện nói miễn phí trong ngày (áp dụng cho tất cả bài học). Hãy nâng cấp Premium để đàm thoại không giới hạn!"
        )

    scenario_row = execute_query(
        "SELECT * FROM ai_practice.roleplay_scenarios WHERE id = %s;",
        (request.scenarioId,),
        fetch_one=True
    )

    system_prompt = scenario_row["system_prompt"] if scenario_row else "You are a friendly English conversation roleplay partner."
    ai_persona = scenario_row["ai_persona"] if scenario_row else "AI Partner"

    system_instruction = (
        f"You are playing the role of: {ai_persona}.\n"
        f"Roleplay Instructions: {system_prompt}\n"
        "Keep your response natural, short, engaging, and in character. Always end with a question or statement that prompts the learner to reply."
    )

    msg_to_send = request.userText or request.userMessage
    reply = gemini_service.chat(
        user_message=msg_to_send,
        system_instruction=system_instruction,
        history=request.history
    )

    new_used = used_today if is_premium else _inc_daily_chats(userId)
    daily_limit = 9999 if is_premium else 20
    remaining = 9999 if is_premium else max(0, daily_limit - new_used)

    res = {
        "scenarioId": request.scenarioId,
        "aiPersona": ai_persona,
        "reply": reply or "That sounds interesting! Tell me more about it.",
        "grammarCorrection": None,
        "betterPhrasing": None,
        "dailyLimit": daily_limit,
        "usedDailyChats": new_used,
        "remainingDailyChats": remaining
    }

    return {
        "status": 200,
        "message": "Phản hồi hội thoại AI Roleplay thành công",
        "data": res
    }

@router.get("/roleplay/quota")
def get_roleplay_quota(userId: int = Query(1), isPremium: bool = Query(False)):
    used = _get_daily_chats(userId)
    limit = 9999 if isPremium else 20
    remaining = 9999 if isPremium else max(0, limit - used)

    return {
        "status": 200,
        "message": "Lấy thông tin hạn mức luyện nói thành công",
        "data": {
            "userId": userId,
            "dailyLimit": limit,
            "usedDailyChats": used,
            "remainingDailyChats": remaining,
            "isPremium": isPremium
        }
    }

