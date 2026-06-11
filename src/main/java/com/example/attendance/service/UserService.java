package com.example.attendance.service;
import java.util.List;
import com.example.attendance.entity.User;
public interface UserService {
    void addUser(User user);
    User findByUsername(String username);
    void update(User user);
    void deleteById(Long id);
    User findById(Long id);
    List<User> findAll();
    List<User> findAllTeachers();
    User login(String username, String password);
}
