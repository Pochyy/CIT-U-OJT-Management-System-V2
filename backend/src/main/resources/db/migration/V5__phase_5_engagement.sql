-- Phase 5: message and announcement text sizing, unread lookup index.

ALTER TABLE messages
    MODIFY COLUMN body VARCHAR(4000) NOT NULL;

ALTER TABLE announcements
    MODIFY COLUMN body VARCHAR(4000) NOT NULL;

CREATE INDEX idx_messages_unread
    ON messages (conversation_id, sender_id, read_at);
