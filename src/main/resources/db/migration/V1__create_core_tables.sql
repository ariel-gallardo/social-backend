CREATE TABLE users (
	id BIGINT NOT NULL AUTO_INCREMENT,
	username VARCHAR(255) NOT NULL,
	password VARCHAR(255) NOT NULL,
	full_name VARCHAR(255),
	avatar_url VARCHAR(2000),
	is_active BOOLEAN NOT NULL DEFAULT FALSE,
	CONSTRAINT pk_users PRIMARY KEY (id),
	CONSTRAINT uk_users_username UNIQUE (username)
);

CREATE TABLE conversation (
	id BIGINT NOT NULL AUTO_INCREMENT,
	updated_at TIMESTAMP NULL,
	CONSTRAINT pk_conversation PRIMARY KEY (id)
);

CREATE TABLE message (
	id BIGINT NOT NULL AUTO_INCREMENT,
	conversation_id BIGINT,
	sender_id BIGINT,
	content TEXT,
	image_url TEXT,
	timestamp TIMESTAMP NULL,
	CONSTRAINT pk_message PRIMARY KEY (id),
	CONSTRAINT fk_message_conversation FOREIGN KEY (conversation_id) REFERENCES conversation (id),
	CONSTRAINT fk_message_sender FOREIGN KEY (sender_id) REFERENCES users (id)
);

CREATE TABLE conversation_participants (
	conversation_id BIGINT NOT NULL,
	user_id BIGINT NOT NULL,
	CONSTRAINT pk_conversation_participants PRIMARY KEY (conversation_id, user_id),
	CONSTRAINT fk_conversation_participants_conversation FOREIGN KEY (conversation_id) REFERENCES conversation (id),
	CONSTRAINT fk_conversation_participants_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE friend_requests (
	id BIGINT NOT NULL AUTO_INCREMENT,
	requester_id BIGINT NOT NULL,
	receiver_id BIGINT NOT NULL,
	status VARCHAR(50) NOT NULL,
	created_at TIMESTAMP NOT NULL,
	updated_at TIMESTAMP NOT NULL,
	CONSTRAINT pk_friend_requests PRIMARY KEY (id),
	CONSTRAINT uk_friend_requests_requester_receiver UNIQUE (requester_id, receiver_id),
	CONSTRAINT fk_friend_requests_requester FOREIGN KEY (requester_id) REFERENCES users (id),
	CONSTRAINT fk_friend_requests_receiver FOREIGN KEY (receiver_id) REFERENCES users (id)
);

CREATE INDEX idx_message_conversation_timestamp ON message (conversation_id, timestamp, id);
CREATE INDEX idx_conversation_participants_user ON conversation_participants (user_id);
CREATE INDEX idx_friend_requests_receiver_status ON friend_requests (receiver_id, status);
CREATE INDEX idx_friend_requests_requester_status ON friend_requests (requester_id, status);
