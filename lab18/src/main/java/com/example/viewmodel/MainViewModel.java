package com.example.viewmodel;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.List;

import com.example.model.User;
import com.example.model.UserRepository;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

public class MainViewModel {
    private final UserRepository repository;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public MainViewModel(UserRepository repository) {
        this.repository = repository;
    }

    public List<User> getAllUsers() throws Exception {
        return repository.getUsers();
    }

    public String addUserManual(String name, String email) throws Exception {
        String cleanName = name == null ? "" : name.trim();
        String cleanEmail = email == null ? "" : email.trim();

        if (cleanName.isEmpty() || cleanEmail.isEmpty()) {
            return "Ошибка: поля name и email не должны быть пустыми.";
        }
        if (repository.emailExists(cleanEmail)) {
            return "Ошибка: пользователь с таким email уже существует.";
        }

        repository.addUser(cleanName, cleanEmail);
        return "Пользователь добавлен.";
    }

    public String importUsersFromJson(File file) throws Exception {
        List<User> importedUsers;
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            Type listType = new TypeToken<List<User>>() {}.getType();
            importedUsers = gson.fromJson(reader, listType);
        }

        if (importedUsers == null) {
            throw new Exception("JSON должен содержать массив объектов пользователей.");
        }

        return repository.saveImportedUsers(importedUsers);
    }

    public void exportUsersToJson(File file) throws Exception {
        List<User> users = repository.getUsers();
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            gson.toJson(users, writer);
        }
    }
}