CREATE INDEX idx_conversation_updated_at_id ON conversation (updated_at, id);
CREATE INDEX idx_message_sender_timestamp ON message (sender_id, timestamp, id);
CREATE INDEX idx_friend_requests_requester_receiver_status ON friend_requests (requester_id, receiver_id, status);
CREATE INDEX idx_friend_requests_receiver_requester_status ON friend_requests (receiver_id, requester_id, status);
CREATE INDEX idx_users_full_name ON users (full_name);
