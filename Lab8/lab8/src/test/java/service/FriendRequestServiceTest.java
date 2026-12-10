package service;

import org.example.domain.FriendRequest;
import org.example.domain.FriendRequestStatus;
import org.example.domain.User;
import org.example.domain.exception.ValidationException;
import org.example.repository.FriendRequestDbRepository;
import org.example.repository.Repository;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link FriendRequestService} using Mockito mocks (no database access).
 */
@ExtendWith(MockitoExtension.class)
public class FriendRequestServiceTest {
    @Mock
    private FriendRequestDbRepository friendRequestRepository;

    @Mock
    private Repository<Long, User> userRepository;

    @Mock
    private FriendshipService friendshipService;

    @InjectMocks
    private FriendRequestService friendRequestService;

    private User sender;
    private User receiver;

    @BeforeEach
    void setUp() {
        sender = new User("Ana", "Pop");
        sender.setId(1L);

        receiver = new User("Ion", "Ionescu");
        receiver.setId(2L);
    }

    /**
     * Verifies that sending a friend request to oneself throws {@link ValidationException} and does not persist anything.
     */
    @Test
    void sendFriendRequest_toSelf_throwsValidationException() {
        assertThrows(ValidationException.class,
                () -> friendRequestService.sendFriendRequest(1L, 1L));

        verify(friendRequestRepository, never()).save(any());
    }

    /**
     * Verifies that sending a friend request when a PENDING request already exists between the same two users throws {@link ValidationException}.
     */
    @Test
    void sendFriendRequest_duplicatePendingRequest_throwsValidationException() {
        when(userRepository.findOne(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findOne(2L)).thenReturn(Optional.of(receiver));
        when(friendshipService.getAllFriendships()).thenReturn(List.of());

        FriendRequest existingPending = new FriendRequest(1L, 2L, FriendRequestStatus.PENDING, LocalDateTime.now());
        existingPending.setId(10L);
        when(friendRequestRepository.findAll()).thenReturn(List.of(existingPending));

        assertThrows(ValidationException.class,
                () -> friendRequestService.sendFriendRequest(1L, 2L));

        verify(friendRequestRepository, never()).save(any());
    }

    /**
     * Verifies that approving a pending friend request updates its status to APPROVED and saves the corresponding friendship.
     */
    @Test
    void approveRequest_validPendingRequest_updatesStatusAndSavesFriendship() {
        FriendRequest pendingRequest = new FriendRequest(1L, 2L, FriendRequestStatus.PENDING, LocalDateTime.now());
        pendingRequest.setId(10L);

        when(friendRequestRepository.findOne(10L)).thenReturn(Optional.of(pendingRequest));

        FriendRequest result = friendRequestService.approveRequest(10L, 2L);

        assertEquals(FriendRequestStatus.APPROVED, result.getStatus());
        verify(friendRequestRepository).update(pendingRequest);
        verify(friendshipService).addFriendship(1L, 2L);
    }

    /**
     * Verifies that rejecting a pending friend request updates its status to REJECTED and does NOT save any friendship.
     */
    @Test
    void rejectRequest_validPendingRequest_updatesStatusAndDoesNotSaveFriendship() {
        FriendRequest pendingRequest = new FriendRequest(1L, 2L, FriendRequestStatus.PENDING, LocalDateTime.now());
        pendingRequest.setId(10L);

        when(friendRequestRepository.findOne(10L)).thenReturn(Optional.of(pendingRequest));

        FriendRequest result = friendRequestService.rejectRequest(10L, 2L);

        assertEquals(FriendRequestStatus.REJECTED, result.getStatus());
        verify(friendRequestRepository).update(pendingRequest);
        verify(friendshipService, never()).addFriendship(anyLong(), anyLong());
    }
}
