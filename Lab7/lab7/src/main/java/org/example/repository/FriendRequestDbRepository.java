package org.example.repository;

import org.example.domain.FriendRequest;
import org.example.domain.FriendRequestStatus;
import org.example.domain.exception.RepositoryException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository implementation for persisting {@link FriendRequest} entities in PostgreSQL.
 */
public class FriendRequestDbRepository implements Repository<Long, FriendRequest> {
    private final String url;
    private final String username;
    private final String password;

    /**
     * Constructs a new FriendRequestDbRepository with the given database credentials.
     * @param url      the database connection URL
     * @param username the database username
     * @param password the database password
     */
    public FriendRequestDbRepository(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    /**
     * Finds a friend request by its identifier.
     * @param id the identifier of the friend request
     * @return an {@link Optional} containing the found request, or {@link Optional#empty()} if not found
     * @throws IllegalArgumentException if id is null
     * @throws RepositoryException      if a database error occurs
     */
    @Override
    public Optional<FriendRequest> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null!");
        }
        String sql = "SELECT * FROM friend_requests WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(extractFriendRequest(rs));
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error: " + e.getMessage(), e);
        }
        return Optional.empty();
    }

    /**
     * Retrieves all friend requests from the database.
     * @return a {@link List} containing all friend requests
     * @throws RepositoryException if a database error occurs
     */
    @Override
    public List<FriendRequest> findAll() {
        List<FriendRequest> requests = new ArrayList<>();
        String sql = "SELECT * FROM friend_requests ORDER BY date DESC";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                requests.add(extractFriendRequest(rs));
            }
        } catch (SQLException e) {
            throw new RepositoryException("Database error: " + e.getMessage(), e);
        }
        return requests;
    }

    /**
     * Saves a new friend request to the database and assigns its generated ID.
     * @param entity the friend request to save
     * @return null if saved successfully
     * @throws IllegalArgumentException if entity is null
     * @throws RepositoryException      if a database error occurs
     */
    @Override
    public FriendRequest save(FriendRequest entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity must not be null!");
        }
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, entity.getFrom());
            statement.setLong(2, entity.getTo());
            statement.setString(3, entity.getStatus().name());
            statement.setTimestamp(4, Timestamp.valueOf(entity.getDate()));

            int affectedRows = statement.executeUpdate();
            if (affectedRows == 0) {
                throw new RepositoryException("Friend request save failed!");
            }
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    entity.setId(generatedKeys.getLong(1));
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RepositoryException("Database error: " + e.getMessage(), e);
        }
    }

    /**
     * Updates the status of an existing friend request in the database.
     * @param entity the friend request containing the updated status
     * @return an {@link Optional} containing the updated request, or {@link Optional#empty()} if not found
     * @throws IllegalArgumentException if entity or its ID is null
     * @throws RepositoryException      if a database error occurs
     */
    public Optional<FriendRequest> update(FriendRequest entity) {
        if (entity == null || entity.getId() == null) {
            throw new IllegalArgumentException("Entity and ID must not be null!");
        }
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, entity.getStatus().name());
            statement.setLong(2, entity.getId());

            int affectedRows = statement.executeUpdate();
            if (affectedRows == 0) {
                return Optional.empty();
            }
            return Optional.of(entity);
        } catch (SQLException e) {
            throw new RepositoryException("Database error: " + e.getMessage(), e);
        }
    }

    /**
     * Deletes a friend request by its identifier.
     * @param id the identifier of the friend request to delete
     * @return an {@link Optional} containing the deleted request, or {@link Optional#empty()} if not found
     * @throws IllegalArgumentException if id is null
     * @throws RepositoryException      if a database error occurs
     */
    @Override
    public Optional<FriendRequest> delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null!");
        }
        Optional<FriendRequest> toDelete = findOne(id);
        if (toDelete.isPresent()) {
            String sql = "DELETE FROM friend_requests WHERE id = ?";
            try (Connection connection = DriverManager.getConnection(url, username, password);
                 PreparedStatement statement = connection.prepareStatement(sql)) {
                statement.setLong(1, id);
                statement.executeUpdate();
            } catch (SQLException e) {
                throw new RepositoryException("Database error: " + e.getMessage(), e);
            }
        }
        return toDelete;
    }

    private FriendRequest extractFriendRequest(ResultSet rs) throws SQLException {
        Long id = rs.getLong("id");
        Long fromId = rs.getLong("from_id");
        Long toId = rs.getLong("to_id");
        FriendRequestStatus status = FriendRequestStatus.valueOf(rs.getString("status"));
        LocalDateTime date = rs.getTimestamp("date").toLocalDateTime();

        FriendRequest request = new FriendRequest(fromId, toId, status, date);
        request.setId(id);
        return request;
    }
}
