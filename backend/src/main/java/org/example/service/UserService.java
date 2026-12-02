package org.example.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import com.baomidou.mybatisplus.spring.service.IService;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.entity.User;

public interface UserService extends IService<User> {
    User login(LoginRequest request);

    User register(RegisterRequest request);

    User findById(Long id);
}
