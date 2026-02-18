package ru.itmo.service;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import ru.itmo.db.UserRepository;
import ru.itmo.model.User;

import java.util.NoSuchElementException;

@ApplicationScoped
public class UserService {

    @Inject
    private UserRepository userRepo;

    public User authenticate(String username, String password) {
        User user = userRepo.findByUsername(username);
        if (user == null || !password.equals(user.getPasswordHash())) {
            throw new IllegalArgumentException("Неверное имя пользователя или пароль");
        }
        return user;
    }

    public User get(Long id) {
        User user = userRepo.findById(id);
        if (user == null) {
            throw new NoSuchElementException("Пользователь с id=" + id + " не найден");
        }
        return user;
    }

    public User findByUsername(String username) {
        return userRepo.findByUsername(username);
    }

    public User create(String username, String password, User.Role role) {
        User existing = userRepo.findByUsername(username);
        if (existing != null) {
            throw new IllegalArgumentException("Пользователь с именем '" + username + "' уже существует");
        }
        
        User user = new User(username, password, role);
        return userRepo.save(user);
    }


}
