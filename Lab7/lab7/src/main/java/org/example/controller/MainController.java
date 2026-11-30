package org.example.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.example.domain.User;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.example.service.UserService;
import org.example.util.observer.Event;
import org.example.util.observer.Observer;

/**
 * Main window controller managing user, friendship, and friend request views.
 */
public class MainController implements Observer<Event> {
    private UserService userService;
    private FriendshipService friendshipService;
    private FriendRequestService friendRequestService;
    private int pageSize;

    private final ObservableList<User> usersModel = FXCollections.observableArrayList();
    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();

    /**
     * Injects the required services and pagination configuration into the controller.
     * @param userService       service managing user operations
     * @param friendshipService service managing friendship operations
     * @param friendRequestService service managing friend request operations
     * @param pageSize          number of items displayed per page
     */
    public void setServices(UserService userService, FriendshipService friendshipService, FriendRequestService friendRequestService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.friendRequestService = friendRequestService;
        this.friendRequestService.addObserver(this::update);
        this.pageSize = pageSize;

        this.userService.addObserver(this::update);
        this.friendshipService.addObserver(this::update);

        initModel();
    }

    private void initModel() {
        // Vom popula usersModel și friendsModel cu datele paginate la B.4
    }

    @Override
    public void update(Event event) {
        initModel();
    }
}
