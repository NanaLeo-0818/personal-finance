package com.example.personalfinance.service;

import com.example.personalfinance.entity.User;
import com.example.personalfinance.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public void register(String username, String password,
                         String confirmPassword) {

        username = username == null ? "" : username.trim();

        if (!username.matches("[A-Za-z0-9_]{3,50}")) {
            throw new IllegalArgumentException(
                    "用户名必须是3～50位字母、数字或下划线");
        }

        if (password == null || password.isBlank()
                || password.length() < 8) {
            throw new IllegalArgumentException(
                    "密码至少8位，且不能全部为空白");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "密码过长，请缩短后重试");
        }

        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }

        if (userMapper.findByUsername(username) != null) {
            throw new IllegalArgumentException("用户名已存在，请换一个");
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("用户名已存在，请换一个");
        }
    }

    public User login(String username, String password) {
        username = username == null ? "" : username.trim();

        if (!username.matches("[A-Za-z0-9_]{3,50}")
                || password == null
                || password.isBlank()
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        User user = userMapper.findByUsername(username);

        if (user == null
                || !passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }

        return user;
    }

    public void changePassword(Long userId, String oldPassword, String newPassword,
                               String confirmPassword) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("请先登录");
        }
        User user = userMapper.findById(userId);
        if (user == null || oldPassword == null
                || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("原密码不正确");
        }
        if (newPassword == null || newPassword.isBlank() || newPassword.length() < 8
                || newPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("新密码至少8位、不能全为空白且不超过72字节");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("新密码不能与原密码相同");
        }
        if (userMapper.updatePasswordHash(userId, user.getPasswordHash(),
                passwordEncoder.encode(newPassword)) != 1) {
            throw new IllegalArgumentException("密码已变化，请重新登录后重试");
        }
    }
}

