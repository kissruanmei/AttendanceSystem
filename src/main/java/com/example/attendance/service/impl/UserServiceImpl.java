package com.example.attendance.service.impl;

import com.example.attendance.dao.UserDao;
import com.example.attendance.entity.User;
import com.example.attendance.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;


@Service
public class UserServiceImpl implements UserService {
    private final UserDao userDao;
    public UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }
    @Override
    public void addUser(User user){
        userDao.insert(user);
    }
    @Override
    public User findByUsername(String username) {
        return userDao.findByUsername(username);
    }
    @Override
    public void update(User user) {
        userDao.update(user);
    }

    @Override
    public void deleteById(Long id) {
        userDao.deleteById(id);
    }

    @Override
    public User findById(Long id) {
        return userDao.findById(id);
    }

    @Override
    public List<User> findAll() {
        return userDao.findAll();
    }
    @Override
    public List<User> findAllTeachers() {
        return userDao.findAllTeachers();
    }
    @Override
    public User login(String username, String password) {
        User user = userDao.findByUsername(username);
        // 简单的登录逻辑校验
        if (user != null && user.getPassword().equals(password)) {
            return user;
        }
        return null;
    }
}
