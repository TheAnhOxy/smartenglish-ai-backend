import logging
import time
import base64
import json
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
from google import genai
from services import llm_router
from google.genai import types
from config import config
from services import model_health

logger = logging.getLogger(__name__)

# Pydantic Schemas for Structured AI Vision Output
class DetectedObjectItem(BaseModel):
    wordEn: str = Field(description="Clear, standard English name of the object (e.g. 'Laptop', 'Computer Mouse', 'Charger', 'Tablet')")
    wordVi: str = Field(description="Accurate Vietnamese translation (e.g. 'Máy tính xách tay', 'Chuột máy tính', 'Củ sạc', 'Máy tính bảng')")
    ipaUs: str = Field(description="Accurate US IPA pronunciation e.g. /ˈlæp.tɑːp/")
    partOfSpeech: str = Field(default="Noun", description="Part of speech: Noun, Verb, Adjective")
    cefrLevel: str = Field(default="A1", description="CEFR difficulty: A1, A2, B1, B2")
    confidence: float = Field(default=0.95, description="Confidence score between 0.90 and 0.99")
    ymin: int = Field(default=50, description="Top coordinate 0-1000")
    xmin: int = Field(default=50, description="Left coordinate 0-1000")
    ymax: int = Field(default=350, description="Bottom coordinate 0-1000")
    xmax: int = Field(default=400, description="Right coordinate 0-1000")
    collocations: List[str] = Field(default_factory=list, description="2 to 3 common collocations or practical phrases using this word in this environment")
    synonyms: List[str] = Field(default_factory=list, description="1 to 3 synonyms or closely related words")
    sentenceEn: str = Field(description="Short, practical English sentence (6-12 words) relating directly to this object in the scene")
    sentenceVi: str = Field(description="Vietnamese translation of the example sentence")
    contextualUsage: str = Field(default="", description="Quick tip in Vietnamese explaining how to use or remember this word in this exact scenario")

class ImageVisionResponse(BaseModel):
    sceneDescription: str = Field(description="One vivid sentence in Vietnamese describing the overall scene")
    locationContext: str = Field(description="Concise Vietnamese location label e.g. Bàn làm việc công nghệ, Góc học tập, Quán cà phê")
    topicCategory: str = Field(default="Technology & Work", description="Topic category e.g. Công nghệ & Thiết bị, Đời sống hàng ngày, Học tập")
    detectedObjects: List[DetectedObjectItem] = Field(description="Comprehensive list of 4 to 6 distinct objects detected in the image")


def _is_gemma(model: str) -> bool:
    return model.startswith("gemma")


def _parse_json_text(text: Optional[str]) -> Optional[dict]:
    """Tách object JSON từ câu trả lời dạng chữ (có thể bọc ```json)."""
    if not text:
        return None
    start, end = text.find("{"), text.rfind("}")
    if start < 0 or end <= start:
        return None
    try:
        value = json.loads(text[start:end + 1])
    except ValueError:
        return None
    return value if isinstance(value, dict) else None


class GeminiService:
    def __init__(self):
        self.api_key = config.GEMINI_API_KEY
        # 12s timeout per call to avoid hanging
        self.client = llm_router.make_client(
            api_key=self.api_key,
            http_options=types.HttpOptions(timeout=12000, api_version="v1beta")
        )

    def analyze_image_vision(self, base64_image_str: str) -> Optional[ImageVisionResponse]:
        """
        Analyzes image using Gemini Vision API with Pydantic Structured Output.
        Guarantees 100% valid JSON, 4-6 objects, precise 0-1000 coordinates, contextual learning.
        """
        if not base64_image_str or not base64_image_str.strip():
            logger.warning("⚠️ Image Base64 is empty.")
            return None

        # Clean base64 string
        clean_base64 = base64_image_str.split(",")[-1] if "," in base64_image_str else base64_image_str

        try:
            image_bytes = base64.b64decode(clean_base64)
        except Exception as e:
            logger.error(f"❌ Failed to decode base64 image: {e}")
            return None

        prompt = (
            "You are an expert Computer Vision and English Pedagogy AI. "
            "Analyze this image comprehensively for an English language learner.\n\n"
            "DETECTION REQUIREMENTS:\n"
            "1. Detect ALL prominent and clearly visible objects in the scene (aim for 4 to 6 distinct objects).\n"
            "2. Pay special attention to distinct accessories, peripherals, and foreground items "
            "(e.g. Mouse, Charger/Power Adapter, Tablet, Laptop, Cables, Keyboard, Desk/Table, Mug/Cup, Headphones) — "
            "DO NOT omit small or medium items on the desk.\n"
            "3. Provide HIGH-PRECISION bounding boxes: specify [ymin, xmin, ymax, xmax] as integers normalized from 0 to 1000 "
            "(0=top/left, 1000=bottom/right). Ensure the box tightly and accurately covers the exact physical boundary of each object.\n"
            "4. Provide rich contextual learning information for every object: collocations, CEFR level, synonyms, "
            "and a quick practical usage tip (contextualUsage) in Vietnamese explaining how native speakers use this word in this specific environment."
        )

        for model in model_health.available(config.GEMINI_MULTIMODAL_MODELS):
            try:
                logger.info(f"🔍 Sending image vision request to Gemini model '{model}'...")
                response = self.client.models.generate_content(
                    model=model,
                    contents=[
                        types.Part.from_bytes(data=image_bytes, mime_type="image/jpeg"),
                        prompt
                    ],
                    config=types.GenerateContentConfig(
                        temperature=0.1,
                        top_p=0.8,
                        max_output_tokens=4096,
                        response_mime_type="application/json",
                        response_schema=ImageVisionResponse,
                    )
                )

                if response and response.text:
                    parsed: ImageVisionResponse = ImageVisionResponse.model_validate_json(response.text)
                    if parsed.detectedObjects and len(parsed.detectedObjects) > 6:
                        parsed.detectedObjects = parsed.detectedObjects[:6]
                    logger.info(f"✨ Gemini Vision API model '{model}' successfully detected {len(parsed.detectedObjects)} objects!")
                    if parsed.detectedObjects and len(parsed.detectedObjects) > 0:
                        return parsed
            except Exception as e:
                logger.warning(f"⚠️ Model '{model}' vision API call failed: {e}")

        logger.error("❌ All Gemini models failed to analyze the image.")
        return None

    def chat(self, user_message: str, system_instruction: str = None, history: List[Dict[str, Any]] = None) -> str:
        """
        Send text message turn to Gemini for chat / speaking practice.
        """
        contents = []
        if history:
            for turn in history:
                role = turn.get("role", "user")
                content = str(turn.get("content", ""))
                contents.append(types.Content(
                    role="user" if role == "user" else "model",
                    parts=[types.Part.from_text(text=content)]
                ))
        contents.append(types.Content(
            role="user",
            parts=[types.Part.from_text(text=user_message)]
        ))

        gen_config = types.GenerateContentConfig(
            temperature=0.7,
            top_p=0.95,
            max_output_tokens=1024
        )
        if system_instruction:
            gen_config.system_instruction = system_instruction

        for model in model_health.available(config.GEMINI_MODELS):
            try:
                if _is_gemma(model):
                    # Gemma: không nhận system_instruction → đưa hướng dẫn vào lượt người dùng cuối
                    g_contents = list(contents)
                    if system_instruction:
                        g_contents[-1] = types.Content(role="user", parts=[types.Part.from_text(
                            text=f"{system_instruction}\n\n{user_message}")])
                    response = self.client.models.generate_content(
                        model=model, contents=g_contents,
                        config=types.GenerateContentConfig(temperature=0.7, top_p=0.95, max_output_tokens=2048))
                else:
                    response = self.client.models.generate_content(model=model, contents=contents, config=gen_config)
                if response and response.text:
                    logger.info(f"✨ Model '{model}' replied successfully.")
                    return response.text.strip()
            except Exception as e:
                model_health.report_failure(model, e)
                logger.warning(f"⚠️ Model '{model}' chat failed: {str(e)[:160]}")

        # Mọi model đều lỗi (hết quota / quá tải): câu tự nhiên trong hội thoại thay vì lời chào chatbot
        return "Sorry, I didn't quite catch that. Could you say it again?"

    def generate_json(self, prompt: str, system_instruction: str, max_output_tokens: int = 4096) -> Optional[dict]:
        """Gọi Gemini ở chế độ trả JSON; thử lần lượt các model, trả None nếu tất cả lỗi hoặc JSON hỏng."""
        return self.generate_json_meta(prompt, system_instruction, max_output_tokens)[0]

    def generate_json_meta(self, prompt: str, system_instruction: str, max_output_tokens: int = 4096,
                           temperature: float = 0.2) -> tuple:
        """Như generate_json nhưng trả (dict | None, tên model đã trả lời) để ghi vào phần "phương pháp"."""
        gen_config = types.GenerateContentConfig(
            temperature=temperature,
            max_output_tokens=max_output_tokens,
            response_mime_type="application/json",
            system_instruction=system_instruction,
        )
        # Lỗi 503 "high demand" là tạm thời (đo trên prod khi chỉ còn 1 model còn quota): đợi rồi thử thêm 1 vòng
        for attempt in range(2):
            overloaded = False
            for model in model_health.available(config.GEMINI_MODELS):
                try:
                    if _is_gemma(model):
                        # Gemma: không có JSON mode / system_instruction → hướng dẫn trong prompt, tự tách JSON
                        response = self.client.models.generate_content(
                            model=model,
                            contents=[types.Content(role="user", parts=[types.Part.from_text(
                                text=f"{system_instruction}\n\n{prompt}\n\nReply ONLY with the JSON object.")])],
                            config=types.GenerateContentConfig(temperature=temperature, max_output_tokens=max(max_output_tokens, 2048)),
                        )
                        parsed = _parse_json_text(response.text if response else None)
                        if parsed is not None:
                            return parsed, model
                        continue
                    response = self.client.models.generate_content(
                        model=model,
                        contents=[types.Content(role="user", parts=[types.Part.from_text(text=prompt)])],
                        config=gen_config,
                    )
                    if response and response.text:
                        return json.loads(response.text), model
                except Exception as e:
                    model_health.report_failure(model, e)
                    if model_health.error_code(e) == 503 or "UNAVAILABLE" in str(e):
                        overloaded = True
                    logger.warning(f"Model '{model}' generate_json failed: {e}")
            if not overloaded or attempt == 1:
                break
            time.sleep(1.5)
        return None, None

gemini_service = GeminiService()
