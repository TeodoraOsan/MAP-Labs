package org.example;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;
import org.example.controller.MainController;
import org.example.domain.Friendship;
import org.example.domain.Tuple;
import org.example.domain.User;
import org.example.domain.exception.ValidationException;
import org.example.domain.validator.FriendshipValidator;
import org.example.domain.validator.UserValidator;
import org.example.domain.validator.Validator;
import org.example.repository.FriendRequestDbRepository;
import org.example.repository.Repository;
import org.example.repository.RepositoryFactory;
import org.example.service.FriendRequestService;
import org.example.service.FriendshipService;
import org.example.service.ReportService;
import org.example.service.UserService;

import java.io.IOException;

/**
 * JavaFX application entry point.
 * Initializes repositories and services via factory and injects them into the main controller.
 */
public class StartApplication extends Application {

    @Override
    public void start(Stage primaryStage) throws IOException {
        Validator<User> baseUserValidator = new UserValidator();
        Validator<User> composedUserValidator = baseUserValidator.andThen(user -> {
            if (user.getFirstName().length() < 2) {
                throw new ValidationException("First name must contain at least 2 characters!");
            }
        });
        FriendshipValidator friendshipValidator = new FriendshipValidator();

        RepositoryFactory factory = new RepositoryFactory();
        Repository<Long, User> userRepository = factory.createUserRepository(composedUserValidator);
        Repository<Tuple<Long, Long>, Friendship> friendshipRepository = factory.createFriendshipRepository(friendshipValidator);

        FriendshipService friendshipService = new FriendshipService(friendshipRepository, userRepository);
        UserService userService = new UserService(userRepository, friendshipService);
        int pageSize = factory.getPageSize();

        FriendRequestDbRepository friendRequestRepository = factory.createFriendRequestRepository();
        FriendRequestService friendRequestService = new FriendRequestService(
                friendRequestRepository, userRepository, friendshipService
        );
        ReportService reportService = new ReportService(
                userRepository, friendshipRepository, friendRequestRepository
        );

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/views/main-view.fxml"));
        Scene scene = new Scene(loader.load());

        MainController controller = loader.getController();
        controller.setServices(userService, friendshipService, friendRequestService, pageSize, reportService);

        primaryStage.setTitle("Social Network");
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}