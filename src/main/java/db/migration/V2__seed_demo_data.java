package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class V2__seed_demo_data extends BaseJavaMigration {

    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        String encodedPassword = PASSWORD_ENCODER.encode("password");

        UserSeed me = ensureUser(connection, "me", "Alex Johnson", "https://lh3.googleusercontent.com/aida-public/AB6AXuA7R2HB2LyPIOQOlvhMEoWlxmwZxRrbax9aa9UZwn76xz5vQL8Stn-kEhrISmXjGn-Neg6t8fb3ooz_VUTT040nbae_Vs0e7S8lVbD5utry1KKmh1ABiM8BZce73uLtGtySpzGyexai7pX9BAa0CrFskPQrArHsbrAyzOfxriUwcRfVhDqpBzBd1S2aoLtQv9BY3jP3SJZ0EwnOXSOcGXZl1ySkQEtCC005KUNVAceHhF85YksZTp_MTiB3r1U8_OUrCcj9LwqBIeHg", encodedPassword);
        UserSeed sarah = ensureUser(connection, "sarah", "Sarah Jenkins", "https://lh3.googleusercontent.com/aida-public/AB6AXuDRdDjtymw60WKCDBajAU40DUJVQfMZL2grdUCbBYPUNBOQ7Qno4bVZbe40myneuhyWPH4eyNZEliCqGQGWriQPc7lXT_wBt_e8XifzFYx4iTjainD69hwM4_uKCOo3ECROsNeHosWKUxVUA5oBOUgRlB7aW2gzzmpfjEfoKyYTf7IPUsnVulTCAYCOehCTknGmxDJS2E30VQ0SzMjetvxMEVaoeCl58wUZyvfQA5A3ut4HsZsodUEIZeIFkXzpaRw3nFZnDG7oiAjV", encodedPassword);
        UserSeed michael = ensureUser(connection, "michael", "Michael Chen", "https://lh3.googleusercontent.com/aida-public/AB6AXuDQ8kWR_ReJewRv_zNZ_3GZ9GNSVpXqlYYOvAj8HFNzDsypYvQ5iNC72kEkoZAk146CCJnB-MTHFgp1ME5to9P3qIYfNR4j9s4BMx2z92JsoYHV4XAUDO6nnVlOSqkyWRgxWQqXFUarJWYKuJCuqhrQDmUq4sFT02f_EL22CNvYnPRR3YxWsC41yd9ROBZ83QHXAH53X7WVwwF3rWRRy_iZL0d_wpQzo406VfpoQ_kZopWGf-OqNb54xSrIfKEnKaS6kYzGgvtRpVmc", encodedPassword);
        ensureUser(connection, "elena", "Elena Rodriguez", "https://lh3.googleusercontent.com/aida-public/AB6AXuC2iJAzOAwqO9m6sCLB-TJ5hb43bw6vRRTzWd77nDPmWCB7K7XlSGHcGkoiYkqHCtqG2XqVOWfDn_3awxt1dd0o_eJbNfH0fUVreUdejywl8ML-8CpbQ4yFIlbvvfpy0yoG1BAYyWi1spAI35oxktCU0mQ3VzVyyKfZfa1Y2Ow-31RY1z4agERpFDsgBBdoSL6AslV3ezAOosBqZ4e6Vox0-dSsPllnidfMUK2twY0T9r7qgrvUKN2Urn7Qug0w0dMEoARILPnrLPUC", encodedPassword);
        ensureUser(connection, "lucas", "Lucas Pereira", "https://ui-avatars.com/api/?name=Lucas+Pereira", encodedPassword);
        ensureUser(connection, "sofia", "Sofia Morales", "https://ui-avatars.com/api/?name=Sofia+Morales", encodedPassword);
        ensureUser(connection, "ariel", "Ariel Gallardo", "https://ui-avatars.com/api/?name=Ariel+Gallardo", encodedPassword);

        LocalDateTime now = LocalDateTime.now();

        ensureAcceptedFriendship(connection, me.id(), sarah.id(), now.minusDays(5));
        ensureAcceptedFriendship(connection, me.id(), michael.id(), now.minusDays(4));

        long meSarahConversationId = findOrCreateDirectConversation(connection, me.id(), sarah.id(), now.minusMinutes(14));
        seedMessagesIfEmpty(connection, meSarahConversationId, List.of(
                new MessageSeed(me.id(), "Hey! Did you see the latest wireframes for the dashboard?", null, now.minusMinutes(20)),
                new MessageSeed(sarah.id(), "Not yet, I was just about to open Figma. Are they in the same file?", null, now.minusMinutes(18)),
                new MessageSeed(me.id(), "Yeah, check the \"V2 Concepts\" page. I've attached a quick preview below too!", null, now.minusMinutes(16)),
                new MessageSeed(sarah.id(), "That looks incredibly clean! The dark mode palette is perfect.", null, now.minusMinutes(14))
        ));

        long meMichaelConversationId = findOrCreateDirectConversation(connection, me.id(), michael.id(), now.minusHours(4));
        seedMessagesIfEmpty(connection, meMichaelConversationId, List.of(
                new MessageSeed(michael.id(), "The project looks great so far.", null, now.minusHours(4))
        ));
    }

    private UserSeed ensureUser(Connection connection, String username, String fullName, String avatarUrl, String encodedPassword) throws SQLException {
        Long existingId = findUserIdByUsername(connection, username);
        if (existingId != null) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "UPDATE users SET full_name = ?, avatar_url = ?, password = ?, is_active = ? WHERE id = ?")) {
                statement.setString(1, fullName);
                statement.setString(2, avatarUrl);
                statement.setString(3, encodedPassword);
                statement.setBoolean(4, false);
                statement.setLong(5, existingId);
                statement.executeUpdate();
            }
            return new UserSeed(existingId, username);
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO users (username, password, full_name, avatar_url, is_active) VALUES (?, ?, ?, ?, ?)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, username);
            statement.setString(2, encodedPassword);
            statement.setString(3, fullName);
            statement.setString(4, avatarUrl);
            statement.setBoolean(5, false);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return new UserSeed(generatedKeys.getLong(1), username);
                }
            }
        }

        throw new SQLException("Could not create demo user " + username);
    }

    private Long findUserIdByUsername(Connection connection, String username) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("SELECT id FROM users WHERE username = ?")) {
            statement.setString(1, username);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return resultSet.getLong("id");
                }
            }
        }
        return null;
    }

    private long findOrCreateDirectConversation(Connection connection, long firstUserId, long secondUserId, LocalDateTime fallbackUpdatedAt) throws SQLException {
        List<Long> conversationIds = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT c.id
                FROM conversation c
                JOIN conversation_participants cp ON cp.conversation_id = c.id
                GROUP BY c.id
                HAVING COUNT(*) = 2
                   AND SUM(CASE WHEN cp.user_id = ? THEN 1 ELSE 0 END) = 1
                   AND SUM(CASE WHEN cp.user_id = ? THEN 1 ELSE 0 END) = 1
                ORDER BY c.id
                """)) {
            statement.setLong(1, firstUserId);
            statement.setLong(2, secondUserId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    conversationIds.add(resultSet.getLong("id"));
                }
            }
        }

        if (!conversationIds.isEmpty()) {
            long canonicalConversationId = conversationIds.get(0);
            updateConversationTimestamp(connection, canonicalConversationId, fallbackUpdatedAt);
            return canonicalConversationId;
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "INSERT INTO conversation (updated_at) VALUES (?)",
                Statement.RETURN_GENERATED_KEYS)) {
            statement.setTimestamp(1, Timestamp.valueOf(fallbackUpdatedAt));
            statement.executeUpdate();
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (!generatedKeys.next()) {
                    throw new SQLException("Could not create conversation");
                }
                long conversationId = generatedKeys.getLong(1);
                addParticipant(connection, conversationId, firstUserId);
                addParticipant(connection, conversationId, secondUserId);
                return conversationId;
            }
        }
    }

    private void addParticipant(Connection connection, long conversationId, long userId) throws SQLException {
        try (PreparedStatement existsStatement = connection.prepareStatement(
                "SELECT 1 FROM conversation_participants WHERE conversation_id = ? AND user_id = ?")) {
            existsStatement.setLong(1, conversationId);
            existsStatement.setLong(2, userId);
            try (ResultSet resultSet = existsStatement.executeQuery()) {
                if (resultSet.next()) {
                    return;
                }
            }
        }

        try (PreparedStatement insertStatement = connection.prepareStatement(
                "INSERT INTO conversation_participants (conversation_id, user_id) VALUES (?, ?)")) {
            insertStatement.setLong(1, conversationId);
            insertStatement.setLong(2, userId);
            insertStatement.executeUpdate();
        }
    }

    private void seedMessagesIfEmpty(Connection connection, long conversationId, List<MessageSeed> messages) throws SQLException {
        try (PreparedStatement countStatement = connection.prepareStatement(
                "SELECT COUNT(*) FROM message WHERE conversation_id = ?")) {
            countStatement.setLong(1, conversationId);
            try (ResultSet resultSet = countStatement.executeQuery()) {
                if (resultSet.next() && resultSet.getLong(1) > 0) {
                    return;
                }
            }
        }

        LocalDateTime latestTimestamp = null;
        for (MessageSeed message : messages) {
            try (PreparedStatement insertStatement = connection.prepareStatement(
                    "INSERT INTO message (conversation_id, sender_id, content, image_url, timestamp) VALUES (?, ?, ?, ?, ?)")) {
                insertStatement.setLong(1, conversationId);
                insertStatement.setLong(2, message.senderId());
                insertStatement.setString(3, message.content());
                insertStatement.setString(4, message.imageUrl());
                insertStatement.setTimestamp(5, Timestamp.valueOf(message.timestamp()));
                insertStatement.executeUpdate();
            }
            latestTimestamp = message.timestamp();
        }

        if (latestTimestamp != null) {
            updateConversationTimestamp(connection, conversationId, latestTimestamp);
        }
    }

    private void updateConversationTimestamp(Connection connection, long conversationId, LocalDateTime updatedAt) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE conversation SET updated_at = ? WHERE id = ?")) {
            statement.setTimestamp(1, Timestamp.valueOf(updatedAt));
            statement.setLong(2, conversationId);
            statement.executeUpdate();
        }
    }

    private void ensureAcceptedFriendship(Connection connection, long requesterId, long receiverId, LocalDateTime updatedAt) throws SQLException {
        Long existingId = null;
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT id FROM friend_requests WHERE requester_id = ? AND receiver_id = ?")) {
            statement.setLong(1, requesterId);
            statement.setLong(2, receiverId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    existingId = resultSet.getLong("id");
                }
            }
        }

        if (existingId == null) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "INSERT INTO friend_requests (requester_id, receiver_id, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?)") ) {
                statement.setLong(1, requesterId);
                statement.setLong(2, receiverId);
                statement.setString(3, "ACCEPTED");
                statement.setTimestamp(4, Timestamp.valueOf(updatedAt));
                statement.setTimestamp(5, Timestamp.valueOf(updatedAt));
                statement.executeUpdate();
            }
            return;
        }

        try (PreparedStatement statement = connection.prepareStatement(
                "UPDATE friend_requests SET status = ?, updated_at = ? WHERE id = ?")) {
            statement.setString(1, "ACCEPTED");
            statement.setTimestamp(2, Timestamp.valueOf(updatedAt));
            statement.setLong(3, existingId);
            statement.executeUpdate();
        }
    }

    private record UserSeed(long id, String username) {
    }

    private record MessageSeed(long senderId, String content, String imageUrl, LocalDateTime timestamp) {
    }
}
