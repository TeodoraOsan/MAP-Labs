package org.example.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.example.domain.User;
import org.example.domain.exception.ValidationException;
import org.example.service.UserService;

/**
 * Form used both for adding (user == null) and updating a user.
 */
public class EditUserController {
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;

    private UserService service;
    private User user; // null = add mode
    private boolean saved = false;

    /**
     * Injects the user service and optional user to edit.
     * @param service the user service
     * @param user    the user to edit, or null when adding a new user
     */
    public void setService(UserService service, User user) {
        this.service = service;
        this.user = user;
        if (user != null) {
            firstNameField.setText(user.getFirstName());
            lastNameField.setText(user.getLastName());
        }
    }

    public boolean isSaved() {
        return saved;
    }

    @FXML
    private void onSave() {
        String firstName = firstNameField.getText().trim();
        String lastName = lastNameField.getText().trim();

        User result;
        try {
            result = (user == null)
                    ? service.addUser(firstName, lastName)
                    : service.updateUser(user.getId(), firstName, lastName);
        } catch (ValidationException e) {
            showAlert(Alert.AlertType.ERROR, "Invalid user", String.join("\n", e.getMessage().split(";")));
            return;
        } catch (RuntimeException e) {
            showAlert(Alert.AlertType.ERROR, "Save failed", "Error while saving the user: " + e.getMessage());
            return;
        }

        saved = true;
        showAlert(Alert.AlertType.INFORMATION,
                user == null ? "User saved" : "User updated",
                "\"" + result.getFirstName() + " " + result.getLastName() + "\" was "
                        + (user == null ? "saved" : "updated") + " (id " + result.getId() + ").");
        close();
    }

    @FXML
    private void onCancel() {
        close();
    }

    private void close() {
        ((Stage) firstNameField.getScene().getWindow()).close();
    }

    private void showAlert(Alert.AlertType type, String header, String message) {
        MessageAlert.show(firstNameField, type, header, message);
    }
}