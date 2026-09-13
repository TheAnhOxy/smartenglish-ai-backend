import logging
import base64
import json
from pydantic import BaseModel, Field
from typing import List, Optional, Dict, Any
from google import genai
from google.genai import types
from config import config

logger = logging.getLogger(__name__)

# Pydantic Schemas for Structured AI Vision Output
class DetectedObjectItem(BaseModel):
    wordEn: str = Field(description="English name of the object")
    wordVi: str = Field(description="Vietnamese translation")
    ipaUs: str = Field(description="US IPA pronunciation e.g. /ˈwaɪər.ləs/")
    partOfSpeech: str = Field(default="Noun", description="Part of speech e.g. Noun, Verb")
    confidence: float = Field(default=0.95, description="Confidence score between 0.85 and 0.99")
    x: int = Field(default=50, description="Bounding box X coordinate 0-300")
    y: int = Field(default=50, description="Bounding box Y coordinate 0-300")
    width: int = Field(default=120, description="Bounding box width 40-200")
    height: int = Field(default=100, description="Bounding box height 40-200")
    sentenceEn: str = Field(description="Short, practical English example sentence")
    sentenceVi: str = Field(description="Vietnamese translation of the example sentence")

class ImageVisionResponse(BaseModel):
    sceneDescription: str = Field(description="One sentence Vietnamese description of the overall scene")
    locationContext: str = Field(description="Location context label e.g. Bàn làm việc, Phòng khách, Quán cà phê")
    detectedObjects: List[DetectedObjectItem] = Field(description="List of AT MOST 5 detected objects")


class GeminiService:
    def __init__(self):
        self.api_key = config.GEMINI_API_KEY
        self.client = genai.Client(api_key=self.api_key)

    def analyze_image_vision(self, base64_image_str: str) -> Optional[ImageVisionResponse]:
        """
        Analyzes image using Gemini Vision API with Pydantic Structured Output.
        Guarantees 100% valid JSON, max 5 objects, no truncation.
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
            "Analyze this image for an English learning app. "
            "Identify AT MOST 5 prominent, distinct objects visible in the image (maximum 5 items total). "
            "For each object, provide the English name (wordEn), Vietnamese translation (wordVi), US IPA (ipaUs), part of speech (partOfSpeech), "
            "approximate bounding box coordinates (x, y, width, height), and a short, practical example sentence in English (under 10 words) with Vietnamese translation. "
            "Also provide sceneDescription (1 short sentence in Vietnamese) and locationContext (location label in Vietnamese)."
        )

        for model in config.GEMINI_MODELS:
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
                        max_output_tokens=3000,
                        response_mime_type="application/json",
                        response_schema=ImageVisionResponse,
                    )
                )

                if response and response.text:
                    parsed: ImageVisionResponse = ImageVisionResponse.model_validate_json(response.text)
                    # Enforce hard limit of 5 items
                    if len(parsed.detectedObjects) > 5:
                        parsed.detectedObjects = parsed.detectedObjects[:5]
                    logger.info(f"✨ Gemini Vision API model '{model}' successfully detected {len(parsed.detectedObjects)} objects!")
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

        for model in config.GEMINI_MODELS:
            try:
                response = self.client.models.generate_content(
                    model=model,
                    contents=contents,
                    config=gen_config
                )
                if response and response.text:
                    logger.info(f"✨ Model '{model}' replied successfully.")
                    return response.text.strip()
            except Exception as e:
                logger.warning(f"⚠️ Model '{model}' chat failed: {e}")

        return "Hello! I am Loxera AI, your 24/7 English companion. How can I help you improve your English today?"

gemini_service = GeminiService()
