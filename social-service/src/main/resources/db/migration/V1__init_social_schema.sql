CREATE SCHEMA IF NOT EXISTS social;

CREATE TABLE IF NOT EXISTS social.friendships (
    user_id         BIGINT NOT NULL,
    friend_id       BIGINT NOT NULL,
    status          VARCHAR(20) CHECK (status IN ('PENDING','ACCEPTED','BLOCKED')) DEFAULT 'PENDING',
    requested_by    BIGINT,
    created_at      TIMESTAMPTZ DEFAULT now(),
    responded_at    TIMESTAMPTZ,
    PRIMARY KEY (user_id, friend_id),
    CHECK (user_id <> friend_id)
);

CREATE TABLE IF NOT EXISTS social.user_follows (
    follower_id     BIGINT NOT NULL,
    followee_id     BIGINT NOT NULL,
    created_at      TIMESTAMPTZ DEFAULT now(),
    PRIMARY KEY (follower_id, followee_id),
    CHECK (follower_id <> followee_id)
);

CREATE TABLE IF NOT EXISTS social.community_posts (
    id              BIGSERIAL PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    content         TEXT,
    image_url       TEXT,
    post_type       VARCHAR(20) CHECK (post_type IN ('ACHIEVEMENT','QUESTION','STUDY_LOG','SHARED_DECK','GENERAL')),
    reference_id    BIGINT,
    visibility      VARCHAR(20) CHECK (visibility IN ('PUBLIC_POST','FRIENDS_ONLY','PRIVATE_POST')) DEFAULT 'PUBLIC_POST',
    like_count      INT DEFAULT 0,
    comment_count   INT DEFAULT 0,
    is_pinned       BOOLEAN DEFAULT FALSE,
    is_hidden       BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_social_posts_user ON social.community_posts (user_id);
CREATE INDEX IF NOT EXISTS idx_social_posts_created ON social.community_posts (created_at DESC);

CREATE TABLE IF NOT EXISTS social.post_comments (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT NOT NULL REFERENCES social.community_posts(id) ON DELETE CASCADE,
    user_id         BIGINT NOT NULL,
    content         TEXT NOT NULL,
    parent_comment_id BIGINT REFERENCES social.post_comments(id),
    is_hidden       BOOLEAN DEFAULT FALSE,
    created_at      TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_social_post_comments_post ON social.post_comments (post_id);

CREATE TABLE IF NOT EXISTS social.post_likes (
    post_id     BIGINT NOT NULL REFERENCES social.community_posts(id) ON DELETE CASCADE,
    user_id     BIGINT NOT NULL,
    created_at  TIMESTAMPTZ DEFAULT now(),
    PRIMARY KEY (post_id, user_id)
);

CREATE TABLE IF NOT EXISTS social.post_reports (
    id              BIGSERIAL PRIMARY KEY,
    post_id         BIGINT REFERENCES social.community_posts(id) ON DELETE CASCADE,
    comment_id      BIGINT REFERENCES social.post_comments(id) ON DELETE CASCADE,
    reporter_id     BIGINT NOT NULL,
    reason          VARCHAR(30) CHECK (reason IN ('SPAM','HARASSMENT','INAPPROPRIATE','MISINFORMATION','OTHER')),
    note            TEXT,
    status          VARCHAR(20) CHECK (status IN ('PENDING','REVIEWED','DISMISSED','ACTION_TAKEN')) DEFAULT 'PENDING',
    reviewed_by     BIGINT,
    reviewed_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ DEFAULT now(),
    CHECK (post_id IS NOT NULL OR comment_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_social_post_reports_status ON social.post_reports (status);

CREATE TABLE IF NOT EXISTS social.chat_conversations (
    id                      BIGSERIAL PRIMARY KEY,
    conversation_type       VARCHAR(20) NOT NULL CHECK (conversation_type IN ('DIRECT','GROUP','SUPPORT')),
    name                    VARCHAR(200),
    avatar_url              TEXT,
    created_by              BIGINT NOT NULL,
    support_status          VARCHAR(20) CHECK (support_status IN ('OPEN','PENDING','RESOLVED','CLOSED')),
    assigned_staff_id       BIGINT,
    last_message_id         BIGINT,
    last_message_preview    VARCHAR(200),
    last_message_at         TIMESTAMPTZ,
    is_archived             BOOLEAN DEFAULT FALSE,
    created_at              TIMESTAMPTZ DEFAULT now(),
    CHECK (conversation_type <> 'GROUP' OR name IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS idx_social_chat_conversations_last_message_at ON social.chat_conversations (last_message_at DESC);

CREATE TABLE IF NOT EXISTS social.chat_participants (
    conversation_id         BIGINT NOT NULL REFERENCES social.chat_conversations(id) ON DELETE CASCADE,
    user_id                 BIGINT NOT NULL,
    participant_role        VARCHAR(20) DEFAULT 'MEMBER' CHECK (participant_role IN ('OWNER','ADMIN','MEMBER','STAFF')),
    joined_at               TIMESTAMPTZ DEFAULT now(),
    left_at                 TIMESTAMPTZ,
    last_read_message_id    BIGINT,
    last_read_at            TIMESTAMPTZ,
    is_muted                BOOLEAN DEFAULT FALSE,
    PRIMARY KEY (conversation_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_social_chat_participants_user ON social.chat_participants (user_id) WHERE left_at IS NULL;

CREATE TABLE IF NOT EXISTS social.chat_messages (
    id                      BIGSERIAL PRIMARY KEY,
    conversation_id         BIGINT NOT NULL REFERENCES social.chat_conversations(id) ON DELETE CASCADE,
    sender_id               BIGINT,
    message_type            VARCHAR(20) DEFAULT 'TEXT' CHECK (message_type IN ('TEXT','IMAGE','AUDIO','FILE','SYSTEM')),
    content                 TEXT,
    attachment_url          TEXT,
    reply_to_message_id     BIGINT REFERENCES social.chat_messages(id),
    is_edited                BOOLEAN DEFAULT FALSE,
    edited_at                TIMESTAMPTZ,
    is_deleted               BOOLEAN DEFAULT FALSE,
    deleted_at               TIMESTAMPTZ,
    created_at               TIMESTAMPTZ DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_social_chat_messages_conversation ON social.chat_messages (conversation_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_social_chat_messages_sender ON social.chat_messages (sender_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_chat_conversations_last_message'
    ) THEN
        ALTER TABLE social.chat_conversations
            ADD CONSTRAINT fk_chat_conversations_last_message FOREIGN KEY (last_message_id) REFERENCES social.chat_messages(id);
    END IF;
END $$;

CREATE TABLE IF NOT EXISTS social.chat_message_reads (
    message_id      BIGINT NOT NULL REFERENCES social.chat_messages(id) ON DELETE CASCADE,
    user_id          BIGINT NOT NULL,
    read_at          TIMESTAMPTZ DEFAULT now(),
    PRIMARY KEY (message_id, user_id)
);
