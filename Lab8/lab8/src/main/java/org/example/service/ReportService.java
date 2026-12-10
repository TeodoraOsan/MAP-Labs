package org.example.service;

import org.example.domain.*;
import org.example.dto.report.*;
import org.example.repository.Repository;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Service responsible for computing user and network reports using Java Streams.
 */
public class ReportService {
    private final Repository<Long, User> userRepository;
    private final Repository<Tuple<Long, Long>, Friendship> friendshipRepository;
    private final Repository<Long, FriendRequest> friendRequestRepository;

    /**
     * Constructs a new {@code RaportService} with the required repositories.
     * @param userRepository          repository for accessing user data
     * @param friendshipRepository    repository for accessing friendship data
     * @param friendRequestRepository repository for accessing friend request data
     */
    public ReportService(Repository<Long, User> userRepository,
                         Repository<Tuple<Long, Long>, Friendship> friendshipRepository,
                         Repository<Long, FriendRequest> friendRequestRepository) {
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository must not be null");
        this.friendshipRepository = Objects.requireNonNull(friendshipRepository, "friendshipRepository must not be null");
        this.friendRequestRepository = Objects.requireNonNull(friendRequestRepository, "friendRequestRepository must not be null");
    }

    /**
     * Helper method that loads all friendships once and builds an adjacency map
     * mapping each user ID to the set of their friends' IDs using {@code groupingBy}.
     * @return a map from user ID to the set of connected friend IDs
     */
    private Map<Long, Set<Long>> buildAdjacencyMap() {
        return friendshipRepository.findAll().stream()
                .flatMap(f -> Stream.of(
                        Map.entry(f.getFirstUserId(), f.getSecondUserId()),
                        Map.entry(f.getSecondUserId(), f.getFirstUserId())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    /**
     * Helper method that loads all users once and indexes them by ID.
     * @return a map from user ID to {@link User}
     */
    private Map<Long, User> loadUsersMap() {
        return userRepository.findAll().stream()
                .collect(Collectors.toMap(User::getId, user -> user));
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
        Map<Long, User> usersById = loadUsersMap();

        Stream<HistoryEntry> friendshipEntries = friendshipRepository.findAll().stream()
                .filter(f -> f.getFirstUserId().equals(userId) || f.getSecondUserId().equals(userId))
                .filter(f -> !f.getDate().isBefore(from) && !f.getDate().isAfter(to))
                .map(f -> {
                    Long otherId = f.getFirstUserId().equals(userId) ? f.getSecondUserId() : f.getFirstUserId();
                    return new HistoryEntry("FRIENDSHIP", usersById.get(otherId), "ACCEPTED", f.getDate());
                });

        Stream<HistoryEntry> requestEntries = friendRequestRepository.findAll().stream()
                .filter(r -> r.getFrom().equals(userId) || r.getTo().equals(userId))
                .filter(r -> !r.getDate().isBefore(from) && !r.getDate().isAfter(to))
                .map(r -> {
                    boolean isSent = r.getFrom().equals(userId);
                    Long otherId = isSent ? r.getTo() : r.getFrom();
                    String type = isSent ? "REQUEST SENT" : "REQUEST RECEIVED";
                    return new HistoryEntry(type, usersById.get(otherId), r.getStatus().name(), r.getDate());
                });

        return Stream.concat(friendshipEntries, requestEntries)
                .sorted(Comparator.comparing(HistoryEntry::date))
                .toList();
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
        Map<Long, Set<Long>> friendsByUser = buildAdjacencyMap();

        return userRepository.findAll().stream()
                .map(u -> new UserStat(u, friendsByUser.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::friendCount).reversed()
                        .thenComparing(stat -> stat.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(stat -> stat.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .limit(n)
                .toList();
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
        Map<Long, User> usersById = loadUsersMap();
        Map<Long, Set<Long>> friendsByUser = buildAdjacencyMap();
        Set<Long> directFriends = friendsByUser.getOrDefault(userId, Set.of());

        return directFriends.stream()
                .flatMap(friendId -> friendsByUser.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId) && !directFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(entry -> usersById.containsKey(entry.getKey()))
                .map(entry -> new FriendSuggestion(usersById.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::mutualFriendsCount).reversed()
                        .thenComparing(s -> s.suggestedUser().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.suggestedUser().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .toList();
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
        return friendRequestRepository.findAll().stream()
                .filter(r -> r.getFrom().equals(userId) || r.getTo().equals(userId))
                .collect(Collectors.groupingBy(
                        FriendRequest::getStatus,
                        () -> new EnumMap<>(FriendRequestStatus.class),
                        Collectors.counting()
                ))
                .entrySet().stream()
                .map(e -> new RequestStatusCount(e.getKey(), e.getValue()))
                .toList();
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
        return friendshipRepository.findAll().stream()
                .filter(f -> f.getFirstUserId().equals(userId) || f.getSecondUserId().equals(userId))
                .collect(Collectors.groupingBy(
                        f -> YearMonth.from(f.getDate()),
                        TreeMap::new,
                        Collectors.counting()
                ))
                .entrySet().stream()
                .map(e -> new MonthFriendshipCount(e.getKey(), e.getValue()))
                .toList();
    }
}
