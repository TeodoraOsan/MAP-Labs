package org.example.controller;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.util.Optional;

/**
 * Utility class for displaying JavaFX alerts owned by the window of a given node.
 */
public final class MessageAlert {
    private MessageAlert() {}

    /**
     * Displays an alert dialog owned by the window of the specified node.
     * @param owner   any node inside the parent window
     * @param type    the type of alert
     * @param header  the dialog header text
     * @param message the dialog body message
     * @param buttons optional custom button types
     * @return an {@link Optional} containing the button clicked by the user
     */
    public static Optional<ButtonType> show(Node owner, Alert.AlertType type, String header, String message, ButtonType... buttons) {
        Alert alert = new Alert(type, message, buttons);
        alert.setHeaderText(header);
        Window window = owner.getScene() == null ? null : owner.getScene().getWindow();
        if (window != null) {
            alert.initOwner(window);
            if (window instanceof Stage stage) {
                ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons().setAll(stage.getIcons());
            }
        }
        return alert.showAndWait();
    }

    /**
     * Displays an error alert dialog.
     * @param owner   any node inside the parent window
     * @param header  the error header
     * @param message the error message
     */
    public static void error(Node owner, String header, String message) {
        show(owner, Alert.AlertType.ERROR, header, message);
    }

    /**
     * Displays an informational alert dialog.
     *
     * @param owner   any node inside the parent window
     * @param header  the information header
     * @param message the information message
     */
    public static void info(Node owner, String header, String message) {
        show(owner, Alert.AlertType.INFORMATION, header, message);
    }

    /**
     * Displays a confirmation dialog with YES and NO buttons.
     *
     * @param owner   any node inside the parent window
     * @param header  the confirmation header
     * @param message the confirmation question
     * @return {@code true} if the user clicked YES, {@code false} otherwise
     */
    public static boolean confirm(Node owner, String header, String message) {
        return show(owner, Alert.AlertType.CONFIRMATION, header, message, ButtonType.YES, ButtonType.NO)
                .orElse(ButtonType.NO) == ButtonType.YES;
    }
}