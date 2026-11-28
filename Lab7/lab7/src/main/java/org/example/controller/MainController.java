package org.example.controller;

import org.example.service.FriendshipService;
import org.example.service.UserService;

/**
 * Main window controller managing user, friendship, and friend request views.
 */
public class MainController {
    private UserService userService;
    private FriendshipService friendshipService;
    private int pageSize;

    /**
     * Injects the required services and pagination configuration into the controller.
     * @param userService       service managing user operations
     * @param friendshipService service managing friendship operations
     * @param pageSize          number of items displayed per page
     */
    public void setServices(UserService userService, FriendshipService friendshipService, int pageSize) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.pageSize = pageSize;
    }
}
