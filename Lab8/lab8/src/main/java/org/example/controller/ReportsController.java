package org.example.controller;

import javafx.application.Platform;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.domain.User;
import org.example.dto.report.*;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.example.service.ReportService;
import org.example.service.UserService;
import org.example.util.observer.Event;
import org.example.util.observer.Observer;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Controller for the user reports window displaying activity history (R1), top users by friend count (R2), friend suggestions (R3), and statistical charts (R4).
 * Automatically refreshes displayed reports when underlying user, friendship, or request data changes.
 */
public class ReportsController {
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private ReportService raportService;
    private UserService userService;
    private FriendshipService friendshipService;
    private FriendRequestService friendRequestService;
    private User currentUser;

    private final Observer<Event> dataChangeObserver = this::onDataChanged;

    @FXML private Label headerLabel;

    // R1
    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;
    @FXML private TableView<HistoryEntry> historyTable;
    @FXML
    private TableColumn<HistoryEntry, String> histTypeColumn;
    @FXML private TableColumn<HistoryEntry, String> histUserColumn;
    @FXML private TableColumn<HistoryEntry, String> histStatusColumn;
    @FXML private TableColumn<HistoryEntry, String> histDateColumn;

    // R2
    @FXML private Spinner<Integer> topNSpinner;
    @FXML private TableView<UserStat> topUsersTable;
    @FXML private TableColumn<UserStat, Number> topIdColumn;
    @FXML private TableColumn<UserStat, String> topFirstNameColumn;
    @FXML private TableColumn<UserStat, String> topLastNameColumn;
    @FXML private TableColumn<UserStat, Number> topFriendsCountColumn;

    // R3
    @FXML private TableView<FriendSuggestion> suggestionsTable;
    @FXML private TableColumn<FriendSuggestion, Number> sugIdColumn;
    @FXML private TableColumn<FriendSuggestion, String> sugFirstNameColumn;
    @FXML private TableColumn<FriendSuggestion, String> sugLastNameColumn;
    @FXML private TableColumn<FriendSuggestion, Number> sugMutualCountColumn;

    // R4
    @FXML private PieChart requestsPieChart;
    @FXML private BarChart<String, Number> friendshipsBarChart;

    @FXML
    public void initialize() {
        // R1 columns
        histTypeColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().type()));
        histUserColumn.setCellValueFactory(cell -> {
            User other = cell.getValue().otherUser();
            String label = (other == null)
                    ? "Unknown"
                    : other.getFirstName() + " " + other.getLastName() + " (ID: " + other.getId() + ")";
            return new SimpleStringProperty(label);
        });
        histStatusColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().status()));
        histDateColumn.setCellValueFactory(cell ->
                new SimpleStringProperty(cell.getValue().date().format(DATE_TIME_FORMATTER)));

        // R2 spinner & columns
        topNSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, 100, 5));
        topNSpinner.valueProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                onGenerateTopUsers();
            }
        });
        topIdColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().user().getId()));
        topFirstNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().user().getFirstName()));
        topLastNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().user().getLastName()));
        topFriendsCountColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().friendCount()));

        // R3 columns
        sugIdColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().suggestedUser().getId()));
        sugFirstNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().suggestedUser().getFirstName()));
        sugLastNameColumn.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().suggestedUser().getLastName()));
        sugMutualCountColumn.setCellValueFactory(cell -> new SimpleLongProperty(cell.getValue().mutualFriendsCount()));

        // Default interval for R1: last 30 days up to today
        toDatePicker.setValue(LocalDate.now());
        fromDatePicker.setValue(LocalDate.now().minusDays(30));
    }

    /**
     * Injects services, subscribes to data change events, and loads initial report data.
     * @param raportService        service computing the reports
     * @param userService          service managing users (observed for updates/deletes)
     * @param friendshipService    service managing friendships (observed for changes)
     * @param friendRequestService service managing friend requests (observed for changes)
     * @param currentUser          the user for whom user-specific reports are generated
     * @param stage                the reports window stage (used to unsubscribe on close)
     */
    @SuppressWarnings("unchecked")
    public void setServices(ReportService raportService,
                            UserService userService,
                            FriendshipService friendshipService,
                            FriendRequestService friendRequestService,
                            User currentUser,
                            Stage stage) {
        this.raportService = raportService;
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.friendRequestService = friendRequestService;
        this.currentUser = currentUser;

        updateHeader();

        // Subscribe to all three services so reports update live
        userService.addObserver((Observer) dataChangeObserver);
        friendshipService.addObserver((Observer) dataChangeObserver);
        friendRequestService.addObserver((Observer) dataChangeObserver);

        // Unsubscribe when the reports window is closed
        stage.setOnHidden(e -> {
            userService.removeObserver((Observer) dataChangeObserver);
            friendshipService.removeObserver((Observer) dataChangeObserver);
            friendRequestService.removeObserver((Observer) dataChangeObserver);
        });

        refreshAllReports();
    }

    private void onDataChanged(Event event) {
        Platform.runLater(this::refreshAllReports);
    }

    private void refreshAllReports() {
        // Reload currentUser name from service in case it was updated
        userService.getAllUsers().stream()
                .filter(u -> u.getId().equals(currentUser.getId()))
                .findFirst()
                .ifPresent(updated -> this.currentUser = updated);
        updateHeader();

        onGenerateHistory();
        onGenerateTopUsers();
        onRefreshSuggestions();
        loadCharts();
    }

    private void updateHeader() {
        headerLabel.setText("Reports for " + currentUser.getFirstName() + " " + currentUser.getLastName()
                + " (ID: " + currentUser.getId() + ")");
    }

    @FXML
    private void onGenerateHistory() {
        LocalDate fromDate = fromDatePicker.getValue();
        LocalDate toDate = toDatePicker.getValue();

        if (fromDate == null || toDate == null) {
            MessageAlert.error(historyTable, "Invalid dates", "Please select both start and end dates!");
            return;
        }
        if (fromDate.isAfter(toDate)) {
            MessageAlert.error(historyTable, "Invalid interval", "Start date must be before or equal to end date!");
            return;
        }

        try {
            LocalDateTime from = fromDate.atStartOfDay();
            LocalDateTime to = toDate.atTime(LocalTime.MAX);
            List<HistoryEntry> entries = raportService.getUserHistory(currentUser.getId(), from, to);
            historyTable.setItems(FXCollections.observableList(entries));
        } catch (RuntimeException e) {
            MessageAlert.error(historyTable, "Report error", e.getMessage());
        }
    }

    private void onGenerateTopUsers() {
        Integer n = topNSpinner.getValue();
        if (n == null || n <= 0) {
            MessageAlert.error(topUsersTable, "Invalid N", "Top N must be a positive integer!");
            return;
        }

        try {
            List<UserStat> topUsers = raportService.getTopUsersByFriends(n);
            topUsersTable.setItems(FXCollections.observableList(topUsers));
        } catch (RuntimeException e) {
            MessageAlert.error(topUsersTable, "Report error", e.getMessage());
        }
    }

    private void onRefreshSuggestions() {
        try {
            List<FriendSuggestion> suggestions = raportService.getFriendSuggestions(currentUser.getId());
            suggestionsTable.setItems(FXCollections.observableList(suggestions));
        } catch (RuntimeException e) {
            MessageAlert.error(suggestionsTable, "Report error", e.getMessage());
        }
    }

    private void loadCharts() {
        try {
            // R4a: PieChart for friend requests by status
            List<RequestStatusCount> statusStats = raportService.getRequestStatsByStatus(currentUser.getId());
            var pieData = statusStats.stream()
                    .map(s -> new PieChart.Data(s.status().name() + " (" + s.count() + ")", s.count()))
                    .toList();
            requestsPieChart.setData(FXCollections.observableList(pieData));

            // R4b: BarChart for new friendships per month
            List<MonthFriendshipCount> monthlyStats = raportService.getNewFriendshipsPerMonth(currentUser.getId());
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Friendships");
            monthlyStats.forEach(m -> series.getData().add(new XYChart.Data<>(m.month().toString(), m.count())));
            friendshipsBarChart.getData().setAll(series);
        } catch (RuntimeException e) {
            MessageAlert.error(requestsPieChart, "Chart error", e.getMessage());
        }
    }
}
