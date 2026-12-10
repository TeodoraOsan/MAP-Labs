package org.example.service;

import org.example.domain.FriendRequest;
import org.example.domain.FriendRequestStatus;
import org.example.domain.User;
import org.example.domain.exception.ValidationException;
import org.example.repository.FriendRequestDbRepository;
import org.example.repository.Repository;
import org.example.util.observer.ChangeEventType;
import org.example.util.observer.EntityChangeEvent;
import org.example.util.observer.Observable;
import org.example.util.observer.Observer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Service managing friend request operations and enforcing business rules.
 */
public class FriendRequestService implements Observable<EntityChangeEvent<FriendRequest>> {
    private final FriendRequestDbRepository friendRequestRepository;
    private final Repository<Long, User> userRepository;
    private final FriendshipService friendshipService;
    private final List<Observer<EntityChangeEvent<FriendRequest>>> observers = new ArrayList<>();

    /**
     * Constructs a FriendRequestService with the required repositories and friendship service.
     * @param friendRequestRepository repository for persisting friend requests
     * @param userRepository          repository for verifying users
     * @param friendshipService       service used to check and create friendships
     */
    public FriendRequestService(FriendRequestDbRepository friendRequestRepository,
                                Repository<Long, User> userRepository,
                                FriendshipService friendshipService) {
        this.friendRequestRepository = Objects.requireNonNull(friendRequestRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.friendshipService = Objects.requireNonNull(friendshipService);
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent<FriendRequest>> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent<FriendRequest>> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(EntityChangeEvent<FriendRequest> event) {
        observers.forEach(o -> o.update(event));
    }

    /**
     * Sends a new friend request from one user to another after validating all business rules.
     * @param fromId ID of the sender user
     * @param toId   ID of the receiver user
     * @return the newly created and persisted {@link FriendRequest}
     * @throws IllegalArgumentException if either ID is null
     * @throws ValidationException      if users do not exist, sender equals receiver, they are already friends,
     *                                  or a PENDING request already exists between them in either direction
     */
    public FriendRequest sendFriendRequest(Long fromId, Long toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("Sender and receiver IDs must not be null!");
        }
        if (fromId.equals(toId)) {
            throw new ValidationException("You cannot send a friend request to yourself!");
        }
        if (userRepository.findOne(fromId).isEmpty() || userRepository.findOne(toId).isEmpty()) {
            throw new ValidationException("One or both users do not exist!");
        }

        boolean alreadyFriends = friendshipService.getAllFriendships().stream()
                .anyMatch(f -> (f.getFirstUserId().equals(fromId) && f.getSecondUserId().equals(toId))
                        || (f.getFirstUserId().equals(toId) && f.getSecondUserId().equals(fromId)));
        if (alreadyFriends) {
            throw new ValidationException("These users are already friends!");
        }

        boolean pendingExists = friendRequestRepository.findAll().stream()
                .anyMatch(r -> r.getStatus() == FriendRequestStatus.PENDING &&
                        ((r.getFrom().equals(fromId) && r.getTo().equals(toId))
                                || (r.getFrom().equals(toId) && r.getTo().equals(fromId))));
        if (pendingExists) {
            throw new ValidationException("A pending friend request already exists between these users!");
        }

        FriendRequest request = new FriendRequest(fromId, toId);
        friendRequestRepository.save(request);
        notifyObservers(new EntityChangeEvent<>(ChangeEventType.ADD, request));
        return request;
    }

    /**
     * Approves a pending friend request and creates the corresponding friendship.
     * @param requestId   ID of the friend request
     * @param responderId ID of the user attempting to respond (must be the receiver)
     * @return the updated {@link FriendRequest}
     */
    public FriendRequest approveRequest(Long requestId, Long responderId) {
        return respondToRequest(requestId, responderId, FriendRequestStatus.APPROVED);
    }

    /**
     * Rejects a pending friend request.
     * @param requestId   ID of the friend request
     * @param responderId ID of the user attempting to respond (must be the receiver)
     * @return the updated {@link FriendRequest}
     */
    public FriendRequest rejectRequest(Long requestId, Long responderId) {
        return respondToRequest(requestId, responderId, FriendRequestStatus.REJECTED);
    }

    private FriendRequest respondToRequest(Long requestId, Long responderId, FriendRequestStatus newStatus) {
        if (requestId == null || responderId == null) {
            throw new IllegalArgumentException("Request ID and responder ID must not be null!");
        }

        FriendRequest request = friendRequestRepository.findOne(requestId)
                .orElseThrow(() -> new ValidationException("Friend request does not exist!"));

        if (!request.getTo().equals(responderId)) {
            throw new ValidationException("Only the receiver can respond to this friend request!");
        }
        if (request.getStatus() != FriendRequestStatus.PENDING) {
            throw new ValidationException("This friend request has already been answered!");
        }

        request.setStatus(newStatus);
        friendRequestRepository.update(request);

        if (newStatus == FriendRequestStatus.APPROVED) {
            friendshipService.addFriendship(request.getFrom(), request.getTo());
        }

        notifyObservers(new EntityChangeEvent<>(ChangeEventType.UPDATE, request));
        return request;
    }

    /**
     * Retrieves all friend requests received by a specific user.
     * @param userId ID of the receiver user
     * @return list of friend requests received by the user
     * @throws IllegalArgumentException if userId is null
     */
    public List<FriendRequest> getReceivedRequests(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null!");
        }
        return friendRequestRepository.findAll().stream()
                .filter(r -> r.getTo().equals(userId))
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all friend requests in the system.
     * @return list of all friend requests
     */
    public List<FriendRequest> getAllRequests() {
        return friendRequestRepository.findAll();
    }
}
