package org.example.service;

import org.example.domain.FriendRequest;
import org.example.domain.Friendship;
import org.example.domain.Tuple;
import org.example.domain.User;
import org.example.dto.report.*;
import org.example.repository.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Service responsible for computing user and network reports using Java Streams.
 */
public class RaportService {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    private final Repository<Long, FriendRequest> friendRequestRepository;

    /**
     * Constructs a new {@code RaportService} with the required repositories.
     * @param userRepository          repository for accessing user data
     * @param friendshipRepository    repository for accessing friendship data
     * @param friendRequestRepository repository for accessing friend request data
     */
    public RaportService(Repository<Long, User> userRepository,
                         Repository<Tuple<Long, Long>, Friendship> friendshipRepository,
                         Repository<Long, FriendRequest> friendRequestRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.friendshipRepository = Objects.requireNonNull(friendshipRepository, "friendshipRepository must not be null");
        this.friendRequestRepository = Objects.requireNonNull(friendRequestRepository, "friendRequestRepository must not be null");
    }

    /**
     * R1: Retrieves the chronological activity history (created friendships and sent/received friend requests) for a user within the specified time interval.
     * @param userId the ID of the current user
     * @param from   the start timestamp (inclusive)
     * @param to     the end timestamp (inclusive)
     * @return a chronologically sorted list of {@link HistoryEntry} records
     * @throws IllegalArgumentException if any argument is null or {@code from} is after {@code to}
     */
    public List<HistoryEntry> getUserHistory(Long userId, LocalDateTime from, LocalDateTime to) {
        if (userId == null || from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Invalid user ID or time period!");
        }
        // R1
        return List.of();
    }

    /**
     * R2: Retrieves the top N users ranked by their number of friends in descending order;
     * ties are broken alphabetically by last name and then first name.
     * @param n the maximum number of users to return (must be positive)
     * @return a list of at most {@code n} {@link UserStat} records
     * @throws IllegalArgumentException if {@code n} is not positive
     */
    public List<UserStat> getTopUsersByFriends(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("N must be positive!");
        }
        // R2
        return List.of();
    }

    /**
     * R3: Generates friend suggestions for the current user based on friends of friends who are not already friends with the user, sorted descending by mutual friend count.
     * @param userId the ID of the current user
     * @return a list of {@link FriendSuggestion} records
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<FriendSuggestion> getFriendSuggestions(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null!");
        }
        // R3
        return List.of();
    }

    /**
     * R4 (part 1): Computes the number of friend requests involving the user grouped by status.
     * @param userId the ID of the current user
     * @return a list of {@link RequestStatusCount} records
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<RequestStatusCount> getRequestStatsByStatus(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null!");
        }
        // R4a
        return List.of();
    }

    /**
     * R4 (part 2): Computes the number of new friendships created per month for the user, ordered chronologically.
     * @param userId the ID of the current user
     * @return a chronologically ordered list of {@link MonthFriendshipCount} records
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<MonthFriendshipCount> getNewFriendshipsPerMonth(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null!");
        }
        // R4b
        return List.of();
    }
}
