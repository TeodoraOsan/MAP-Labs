package org.example.controller;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Stage;
import org.example.domain.FriendRequest;
import org.example.domain.FriendRequestStatus;
import org.example.domain.Friendship;
import org.example.domain.User;
import org.example.domain.exception.RepositoryException;
import org.example.domain.exception.ValidationException;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.example.service.ReportService;
import org.example.service.UserService;
import org.example.util.observer.EntityChangeEvent;
import org.example.util.observer.Event;
import org.example.util.observer.Observer;
import org.example.util.paging.Page;
import org.example.util.paging.Pageable;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.StreamSupport;

/**
 * Controller for the user details window displaying paginated friends and friend requests.
 */
public class UserDetailsController implements Observer<Event> {
    private FriendshipService friendshipService;
    private FriendRequestService friendRequestService;
    private User currentUser;
    private int pageSize;
    private ReportService reportService;
    private UserService userService;

    private int currentFriendsPage = 0;
    private int totalFriendsPages = 0;

    private final ObservableList<User> friendsModel = FXCollections.observableArrayList();
    private final ObservableList<FriendRequest> requestsModel = FXCollections.observableArrayList();

    @FXML private Label userHeaderLabel;
    @FXML private TableView<User> friendsTable;
    @FXML private TableColumn<User, Long> friendIdColumn;
    @FXML private TableColumn<User, String> friendFirstNameColumn;
    @FXML private TableColumn<User, String> friendLastNameColumn;
    @FXML private Label friendsPageLabel;
    @FXML private Button prevFriendsBtn;
    @FXML private Button nextFriendsBtn;

    @FXML private TableView<FriendRequest> requestsTable;
    @FXML private TableColumn<FriendRequest, Long> reqIdColumn;
    @FXML private TableColumn<FriendRequest, Long> reqFromColumn;
    @FXML private TableColumn<FriendRequest, FriendRequestStatus> reqStatusColumn;
    @FXML private TableColumn<FriendRequest, LocalDateTime> reqDateColumn;
    @FXML private TextField targetUserIdField;

    @FXML
    public void initialize() {
        friendIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        friendFirstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        friendLastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));
        friendsTable.setItems(friendsModel);

        reqIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        reqFromColumn.setCellValueFactory(new PropertyValueFactory<>("from"));
        reqStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        reqDateColumn.setCellValueFactory(new PropertyValueFactory<>("date"));
        requestsTable.setItems(requestsModel);
    }

    /**
     * Injects services, user context, and pagination size, and registers this controller as an observer.
     * @param friendshipService    service managing friendships
     * @param friendRequestService service managing friend requests
     * @param currentUser          the user whose details are displayed
     * @param stage                the stage hosting this window
     * @param pageSize             number of friends displayed per page
     */
    public void setServices(FriendshipService friendshipService,
                            FriendRequestService friendRequestService,
                            User currentUser,
                            Stage stage,
                            int pageSize,
                            ReportService reportService,
                            UserService userService) {
        this.friendshipService = friendshipService;
        this.friendRequestService = friendRequestService;
        this.currentUser = currentUser;
        this.pageSize = pageSize;
        this.reportService = reportService;
        this.userService = userService;

        userHeaderLabel.setText(currentUser.getFirstName() + " " + currentUser.getLastName()
                + " (ID: " + currentUser.getId() + ")");

        Observer<EntityChangeEvent<Friendship>> friendshipObserver = this::update;
        Observer<EntityChangeEvent<FriendRequest>> requestObserver = this::update;

        this.friendshipService.addObserver(friendshipObserver);
        this.friendRequestService.addObserver(requestObserver);

        stage.setOnCloseRequest(e -> {
            this.friendshipService.removeObserver(friendshipObserver);
            this.friendRequestService.removeObserver(requestObserver);
        });

        initModel();
    }

    private void initModel() {
        loadFriendsPage();
        loadRequests();
    }

    private void loadFriendsPage() {
        try {
            Page<User> page = friendshipService.getFriendsOnPage(
                    currentUser.getId(), new Pageable(currentFriendsPage, pageSize));
            int totalElements = page.getTotalNumberOfElements();
            totalFriendsPages = (int) Math.ceil((double) totalElements / pageSize);

            if (totalFriendsPages > 0 && currentFriendsPage >= totalFriendsPages) {
                currentFriendsPage = totalFriendsPages - 1;
                page = friendshipService.getFriendsOnPage(
                        currentUser.getId(), new Pageable(currentFriendsPage, pageSize));
            }

            List<User> list = StreamSupport.stream(page.getElementsOnPage().spliterator(), false).toList();
            friendsModel.setAll(list);

            int displayPage = totalFriendsPages == 0 ? 0 : currentFriendsPage + 1;
            friendsPageLabel.setText("Page " + displayPage + " / " + totalFriendsPages);
            prevFriendsBtn.setDisable(currentFriendsPage <= 0);
            nextFriendsBtn.setDisable(currentFriendsPage + 1 >= totalFriendsPages);
        } catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.error(friendsTable, "Database error", e.getMessage());
        }
    }

    private void loadRequests() {
        try {
            requestsModel.setAll(friendRequestService.getReceivedRequests(currentUser.getId()));
        } catch (RepositoryException | IllegalArgumentException e) {
            MessageAlert.error(requestsTable, "Database error", e.getMessage());
        }
    }

    @FXML
    private void handlePrevFriendsPage() {
        if (currentFriendsPage > 0) {
            currentFriendsPage--;
            loadFriendsPage();
        }
    }

    @FXML
    private void handleNextFriendsPage() {
        if (currentFriendsPage + 1 < totalFriendsPages) {
            currentFriendsPage++;
            loadFriendsPage();
        }
    }

    @FXML
    private void handleSendRequest() {
        try {
            Long targetId = Long.parseLong(targetUserIdField.getText().trim());
            friendRequestService.sendFriendRequest(currentUser.getId(), targetId);
            targetUserIdField.clear();
            MessageAlert.info(friendsTable, "Success", "Friend request sent!");
        } catch (NumberFormatException e) {
            MessageAlert.error(friendsTable, "Invalid ID", "Target user ID must be a valid number!");
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.error(friendsTable, "Request failed", e.getMessage());
        }
    }

    @FXML
    private void handleApproveRequest() {
        respondToSelectedRequest(true);
    }

    @FXML
    private void handleRejectRequest() {
        respondToSelectedRequest(false);
    }

    private void respondToSelectedRequest(boolean approve) {
        FriendRequest selected = requestsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            MessageAlert.error(requestsTable, "Selection required", "Please select a friend request!");
            return;
        }
        try {
            if (approve) {
                friendRequestService.approveRequest(selected.getId(), currentUser.getId());
            } else {
                friendRequestService.rejectRequest(selected.getId(), currentUser.getId());
            }
        } catch (ValidationException | RepositoryException | IllegalArgumentException e) {
            MessageAlert.error(requestsTable, "Operation failed", e.getMessage());
        }
    }

    @FXML
    private void handleOpenReports() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/reports-view.fxml"));
            Stage reportsStage = new Stage();
            reportsStage.setScene(new Scene(loader.load()));

            ReportsController controller = loader.getController();
            controller.setServices(reportService, userService, friendshipService, friendRequestService, currentUser, reportsStage);

            reportsStage.setTitle("Reports - " + currentUser.getFirstName() + " " + currentUser.getLastName());
            reportsStage.show();
        } catch (IOException e) {
            MessageAlert.error(friendsTable, "Error", "Cannot open reports: " + e.getMessage());
        }
    }

    @Override
    public void update(Event event) {
        initModel();
    }
}