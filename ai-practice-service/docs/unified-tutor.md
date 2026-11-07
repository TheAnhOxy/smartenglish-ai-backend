# Unified Loxera tutor

Implements the user-provided loxera-ai-tutor-unified.md in backend and mobile.

- One Vietnamese-first tutor automatically handles grammar, vocabulary, pronunciation,
  conversation, TOEIC and IELTS. The mobile screen uses one shared input without topic tabs.
- Gemini runs asynchronously with manual function calling: model -> validated tool ->
  function response -> model-generated answer. Four model rounds maximum, four tools per
  round, 24-second orchestration budget, model fallback, 512 output tokens, six history messages.
- Configure GEMINI_API_KEY and ordered GEMINI_MODELS on the backend. Existing configuration
  remains supported; no model key is stored on the phone. JWT_SECRET and database variables
  remain required by the service. Do not use placeholder credentials in deployment.
- POST /api/v1/ai-practice/chat accepts message, cefrLevel, history; topic is no longer used.
  Roles allowed in history: user, assistant, model. Each message is limited to 4000 characters.
- GET /api/v1/ai-practice/chat/quota restores quota on opening/focusing the mobile screen.
  Responses contain quota_used, quota_limit (null for Premium), quota_exceeded, is_premium.
  quota_exceeded on POST means this request was blocked, not that the final allowed reply failed.
- Quota is derived from verified JWT plan, never a client-supplied userPlan. Free/BASIC/STARTER
  have 15 messages/day, Premium is unlimited. Lua reserves quota atomically before LLM execution;
  failed replies refund the original day's reservation. Chat keys are chat:quota:user:YYYY-MM-DD,
  independent of roleplay. Day and TTL follow UTC+7 (Vietnam).
- Redis is required for shared quota across workers and persistence across restarts. Existing
  in-memory startup fallback works only within one process; runtime Redis errors fail closed.
  A hard process crash during a reserved LLM request can consume that slot until midnight.
- The vocabulary tool returns AI-generated information; the prompt does not claim that this
  is a verified dictionary. Text-only pronunciation guidance does not claim to score audio.

## Implementation ledger

1. Backend prompt/tool loop and quota: implemented. New tests first demonstrated absent quota
   metadata, missing independent chat counters, and missing async tool continuation.
2. Mobile contract/profile/quota: implemented. New tests first demonstrated missing quota/error
   markers; verified that failed and quota replies do not enter bounded conversation history.
3. Independent review found and fixed late Redis metadata failure discarding successful replies,
   and stale focus quota responses overwriting post-send metadata. A regression test demonstrates
   the late Redis failure before the fix. Quota request versions guard both mobile screens.

Rulings: retain the existing dirty checkouts to preserve the user's active work; do not commit
unrelated files. Use the supplied implementation plan directly. Reserve/refund quota rather than
check-then-increment to prevent concurrent requests bypassing the 15-message limit. Return the
localized quota message directly without spending an LLM request. Use configurable model order; the live test subsequently proved legacy fallback models unavailable.
Defaults now prioritize gemini-3.5-flash-lite, then gemini-3.5-flash, then gemini-2.5-flash.

## Validation

Backend: python -m unittest discover -s tests -v
Mobile: npm run typecheck; npm test -- --runInBand
Live Gemini and Redis integration require running services and valid backend credentials;
unit tests mock external LLM/service boundaries and exercise local quota behavior.

Final local verification: backend 32 tests passed; mobile 7 suites / 26 tests passed;
TypeScript tsc --noEmit exited 0. Final independent review findings were fixed.
Initial run did not include live services. The following follow-up validation supersedes that limitation.


## Live debugging and voice follow-up

- Fixed 401 interoperability: Java JJWT automatically chooses HS512 with the configured key;
  Python now accepts a fixed allowlist of HS256/HS384/HS512 with the same secret. No unsigned
  tokens, client identity headers or client plan overrides are accepted.
- Live provider checks found the old primary had exhausted provider quota and old fallback
  models returned 404. gemini-3.5-flash-lite was tested successfully and became the default.
  Gemini 3.5 uses minimal thinking for short, low-latency tutor responses.
- Live function calling revealed that this API rejects a `tool` content role. Function results
  now use user content with function_response parts, while preserving model thought signatures.
- The assistant screen now has a microphone. Browser SpeechRecognition supports EN/VI interim
  transcription and automatically submits final speech. Explicit recording mode uses MediaRecorder
  on web and expo-audio on native. Stopping records sends audioBase64 + audioMimeType through
  the same JWT/quota-protected chat endpoint. Audio is capped at 20 seconds in UI and 2 MB on server.
- Server transcribes short recordings then tutors the transcript. A failed transcription refunds
  the single reserved message. A successful voice turn costs one app quota message.
- Voice replies use existing speechService automatically; recording and speech stop on leaving
  the screen. Permission denial, silence and browser speech errors are visible in the UI.
- Runtime AI container was rebuilt/restarted. Gateway HTTP 200 verified with an ephemeral
  HS512 test identity; no real learner account used. Live sample: text 1.71 s, synthetic WAV
  transcription + tutor reply 4.04 s, exact transcript 'Hello, tutor. I want to practice English.'
- Real Redis concurrency check: 25 simultaneous reservations, 15 admitted, 10 blocked;
  all test reservations refunded to zero using an isolated test identity.
- Verification: 35 backend tests passed in the container; 30 mobile tests passed;
  TypeScript passed; Expo web static export passed (separate verification output directory).
- Browser UI automation stopped because URL policy enforcement is unsupported for Cốc Cốc.
  Physical microphone input, actual speaker playback and iOS/Android device behavior still
  require a hands-on test. The live audio test used synthetic speech, not a microphone recording.
