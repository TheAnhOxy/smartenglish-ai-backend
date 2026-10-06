CREATE TABLE IF NOT EXISTS content.ai_chat_conversations (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT NOT NULL,
    user_role           VARCHAR(20) NOT NULL,
    title               VARCHAR(160) NOT NULL DEFAULT 'Cuộc trò chuyện mới',
    summary             TEXT,
    last_message_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    archived            BOOLEAN NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_chat_conversations_user_last_message
    ON content.ai_chat_conversations(user_id, archived, last_message_at DESC);

CREATE TABLE IF NOT EXISTS content.ai_chat_messages (
    id                  BIGSERIAL PRIMARY KEY,
    conversation_id     BIGINT NOT NULL REFERENCES content.ai_chat_conversations(id) ON DELETE CASCADE,
    role                VARCHAR(20) NOT NULL,
    content             TEXT NOT NULL,
    status              VARCHAR(20) NOT NULL DEFAULT 'COMPLETED',
    model_name          VARCHAR(100),
    input_tokens        INTEGER,
    output_tokens       INTEGER,
    latency_ms          BIGINT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ai_chat_messages_conversation_created
    ON content.ai_chat_messages(conversation_id, created_at DESC, id DESC);
