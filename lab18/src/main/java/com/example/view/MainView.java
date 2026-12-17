package com.example.view;

import java.io.File;
import java.util.Optional;

import com.example.model.User;
import com.example.viewmodel.MainViewModel;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.stage.FileChooser;

public class MainView {
    @FXML private ListView<String> userListView;
    @FXML private TextField nameField;
    @FXML private TextField emailField;

    private MainViewModel viewModel;

    public void setViewModel(MainViewModel viewModel) {
        this.viewModel = viewModel;
        updateUserList();
    }

    @FXML
    private void onAddClicked() {
        try {
            String result = viewModel.addUserManual(nameField.getText(), emailField.getText());
            if (result.startsWith("Ошибка")) {
                showAlert(Alert.AlertType.ERROR, "Ошибка валидации", result);
            } else {
                nameField.clear();
                emailField.clear();
                updateUserList();
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка базы данных", "Не удалось добавить запись: " + e.getMessage());
        }
    }

    @FXML
    private void onImportClicked() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите JSON-файл для импорта");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON Files", "*.json"));

        File file = fileChooser.showOpenDialog(userListView.getScene().getWindow());
        if (file == null) {
            return;
        }

        try {
            String report = viewModel.importUsersFromJson(file);
            updateUserList();
            showAlert(Alert.AlertType.INFORMATION, "Отчёт импорта", report);
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка импорта", "Импорт отменён: " + e.getMessage());
        }
    }

    @FXML
    private void onExportClicked() {
        File exportFile = new File("export.json");
        if (exportFile.exists()) {
            Alert confirm = new Alert(
                    Alert.AlertType.CONFIRMATION,
                    "Файл export.json уже существует. Заменить его?",
                    ButtonType.YES,
                    ButtonType.NO
            );
            confirm.setTitle("Подтверждение замены файла");
            confirm.setHeaderText(null);

            Optional<ButtonType> choice = confirm.showAndWait();
            if (choice.isEmpty() || choice.get() != ButtonType.YES) {
                return;
            }
        }

        try {
            viewModel.exportUsersToJson(exportFile);
            showAlert(Alert.AlertType.INFORMATION, "Экспорт выполнен", "Данные экспортированы в export.json");
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка экспорта", "Не удалось экспортировать данные: " + e.getMessage());
        }
    }

    private void updateUserList() {
        try {
            userListView.getItems().clear();
            for (User user : viewModel.getAllUsers()) {
                userListView.getItems().add(
                        user.getId() + " — " + user.getName() + " (" + user.getEmail() + ")"
                );
            }
        } catch (Exception e) {
            showAlert(Alert.AlertType.ERROR, "Ошибка загрузки", "Не удалось загрузить пользователей: " + e.getMessage());
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}