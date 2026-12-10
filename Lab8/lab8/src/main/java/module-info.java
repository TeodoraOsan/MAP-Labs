module org.example {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens org.example to javafx.fxml;
    opens org.example.controller to javafx.fxml;
    opens org.example.domain to javafx.base;
    opens org.example.dto.report to javafx.base;
    opens org.example.service;
    opens org.example.repository;

    exports org.example;
    exports org.example.controller;
    exports org.example.domain;
    exports org.example.dto.report;
    exports org.example.service;
    exports org.example.repository;
}