package org.example.controller;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.domain.User;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.example.service.ReportService;
import org.example.service.UserService;
import org.example.util.observer.Event;
import org.example.util.observer.Observer;
import org.example.util.paging.Page;
import org.example.util.paging.Pageable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Main window controller managing paginated users and CRUD operations.
 */
public class MainController implements Observer<Event> {
    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Long> idColumn;
    @FXML private TableColumn<User, String> firstNameColumn;
    @FXML private TableColumn<User, String> lastNameColumn;
    @FXML private Button previousButton;
    @FXML private Button nextButton;
    @FXML private Label pageLabel;
    @FXML private Button updateButton;
    @FXML private Button deleteButton;
    @FXML private Button detailsButton;
    @FXML private Button reportsButton;

    private UserService userService;
    private FriendshipService friendshipService;
    private FriendRequestService friendRequestService;
    private int pageSize;
    private ReportService reportService;

    private int pageNumber = 0;
    private int totalPages = 1;

    @FXML
    private void initialize() {
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        firstNameColumn.setCellValueFactory(new PropertyValueFactory<>("firstName"));
        lastNameColumn.setCellValueFactory(new PropertyValueFactory<>("lastName"));

        var noSelection = userTable.getSelectionModel().selectedItemProperty().isNull();
        updateButton.disableProperty().bind(noSelection);
        deleteButton.disableProperty().bind(noSelection);
        detailsButton.disableProperty().bind(noSelection);
        reportsButton.disableProperty().bind(noSelection);

        userTable.setRowFactory(tv -> {
            TableRow<User> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    openUserDetails(row.getItem());
                }
            });
            return row;
        });
    }

    /**
     * Injects the required services and pagination configuration into the controller.
     * @param userService          service managing user operations
     * @param friendshipService    service managing friendship operations
     * @param friendRequestService service managing friend request operations
     * @param pageSize             number of items displayed per page
     */
    public void setServices(UserService userService,
                            FriendshipService friendshipService,
                            FriendRequestService friendRequestService,
                            int pageSize,
                            ReportService reportService ) {
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.friendRequestService = friendRequestService;
        this.pageSize = pageSize;
        this.reportService = reportService;

        this.userService.addObserver(this::update);
        loadPage();
    }

    @FXML
    private void onPrevious() {
        if (pageNumber > 0) {
            pageNumber--;
            loadPage();
        }
    }

    @FXML
    private void onNext() {
        if (pageNumber < totalPages - 1) {
            pageNumber++;
            loadPage();
        }
    }

    @FXML
    private void onAdd() {
        openForm(null, "Add user");
    }

    @FXML
    private void onUpdate() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openForm(selected, "Update user");
        }
    }

    @FXML
    private void onDelete() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        if (!MessageAlert.confirm(userTable, "Delete user",
                "Delete \"" + selected.getFirstName() + " " + selected.getLastName()
                        + "\" (id " + selected.getId() + ")?")) {
            return;
        }
        try {
            userService.removeUser(selected.getId());
        } catch (RuntimeException e) {
            MessageAlert.error(userTable, "Delete failed", "Error while deleting: " + e.getMessage());
            return;
        }
        MessageAlert.info(userTable, "User deleted",
                "\"" + selected.getFirstName() + " " + selected.getLastName() + "\" was deleted.");
    }

    @FXML
    private void onOpenDetails() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openUserDetails(selected);
        }
    }

    @FXML
    private void onOpenReports() {
        User selected = userTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            openReports(selected);
        }
    }

    private void openForm(User user, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/edit-user-view.fxml"));
            Stage dialog = new Stage();
            dialog.setScene(new Scene(loader.load()));
            EditUserController controller = loader.getController();
            controller.setService(userService, user);

            Stage owner = (Stage) userTable.getScene().getWindow();
            dialog.initOwner(owner);
            dialog.initModality(Modality.WINDOW_MODAL);
            dialog.getIcons().setAll(owner.getIcons());
            dialog.setTitle(title);
            dialog.setResizable(false);
            dialog.showAndWait();
        } catch (IOException e) {
            MessageAlert.error(userTable, "Error", "Cannot open the form: " + e.getMessage());
        }
    }

    private void openUserDetails(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/user-details-view.fxml"));
            Stage detailsStage = new Stage();
            detailsStage.setScene(new Scene(loader.load()));

            UserDetailsController controller = loader.getController();
            controller.setServices(friendshipService, friendRequestService, user, detailsStage, pageSize, reportService, userService);

            detailsStage.setTitle("Profile - " + user.getFirstName() + " " + user.getLastName());
            detailsStage.show();
        } catch (IOException e) {
            MessageAlert.error(userTable, "Error", "Cannot open user details: " + e.getMessage());
        }
    }

    private void openReports(User user) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/reports-view.fxml"));
            Stage reportsStage = new Stage();
            reportsStage.setScene(new Scene(loader.load()));

            ReportsController controller = loader.getController();
            controller.setServices(reportService, userService, friendshipService, friendRequestService, user, reportsStage);

            reportsStage.setTitle("Reports - " + user.getFirstName() + " " + user.getLastName());
            reportsStage.show();
        } catch (IOException e) {
            MessageAlert.error(userTable, "Error", "Cannot open reports: " + e.getMessage());
        }
    }

    private void loadPage() {
        try {
            Page<User> page = userService.getUsersOnPage(new Pageable(pageNumber, pageSize));
            totalPages = Math.max(1, (page.getTotalNumberOfElements() + pageSize - 1) / pageSize);
            if (pageNumber >= totalPages) {
                pageNumber = totalPages - 1;
                page = userService.getUsersOnPage(new Pageable(pageNumber, pageSize));
            }
            List<User> users = new ArrayList<>();
            page.getElementsOnPage().forEach(users::add);
            userTable.setItems(FXCollections.observableList(users));
            userTable.refresh();
        } catch (RuntimeException e) {
            MessageAlert.error(userTable, "Database error", "Error while loading users: " + e.getMessage());
        }
        pageLabel.setText("Page " + (pageNumber + 1) + " / " + totalPages);
        previousButton.setDisable(pageNumber == 0);
        nextButton.setDisable(pageNumber >= totalPages - 1);
    }

    @Override
    public void update(Event event) {
        loadPage();
    }
}