package org.example.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.repository.AbstractRepository;
import org.example.dto.LoginRequest;
import org.example.dto.RegisterRequest;
import org.example.entity.User;
import org.example.mapper.UserMapper;
import org.example.security.PasswordUtil;
import org.example.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collection;
import java.util.Locale;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CONFLICT;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@Service
public class UserServiceImpl extends AbstractRepository<UserMapper, User> implements UserService {
    private final UserMapper mapper;

    public UserServiceImpl(UserMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public UserMapper getBaseMapper() {
        return mapper;
    }

    @Override
    public boolean saveBatch(Collection<User> entityList, int batchSize) {
        return entityList.stream().allMatch(entity -> mapper.insert(entity) > 0);
    }

    @Override
    public boolean saveOrUpdateBatch(Collection<User> entityList, int batchSize) {
        return entityList.stream().allMatch(this::saveOrUpdate);
    }

    @Override
    public boolean updateBatchById(Collection<User> entityList, int batchSize) {
        return entityList.stream().allMatch(entity -> mapper.updateById(entity) > 0);
    }

    @Override
    public User login(LoginRequest request) {
        if (request == null || !StringUtils.hasText(request.identifier()) || !StringUtils.hasText(request.password())) {
            throw new ResponseStatusException(BAD_REQUEST, "请输入账号和密码");
        }
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("account", request.identifier().trim())
                .or()
                .eq("phone", request.identifier().trim());
        User user = mapper.selectOne(wrapper);
        if (user == null || !PasswordUtil.matches(request.password(), user.getPassword())) {
            throw new ResponseStatusException(UNAUTHORIZED, "账号或密码错误");
        }
        if (PasswordUtil.isLegacy(user.getPassword())) {
            user.setPassword(PasswordUtil.hash(request.password()));
            mapper.updateById(user);
        }
        user.setPassword(null);
        return user;
    }

    @Override
    public User register(RegisterRequest request) {
        validateRegisterRequest(request);
        String account = request.account().trim().toLowerCase(Locale.ROOT);
        String phone = request.phone().trim();
        QueryWrapper<User> duplicateWrapper = new QueryWrapper<>();
        duplicateWrapper.eq("account", account).or().eq("phone", phone);
        if (mapper.selectCount(duplicateWrapper) > 0) {
            throw new ResponseStatusException(CONFLICT, "账号或手机号已被注册");
        }

        User user = new User();
        user.setNickname(request.nickname().trim());
        user.setAccount(account);
        user.setPhone(phone);
        user.setPassword(PasswordUtil.hash(request.password()));
        mapper.insert(user);
        user.setPassword(null);
        return user;
    }

    @Override
    public User findById(Long id) {
        if (id == null) {
            throw new ResponseStatusException(UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        User user = mapper.selectById(id);
        if (user == null) {
            throw new ResponseStatusException(UNAUTHORIZED, "用户不存在，请重新登录");
        }
        user.setPassword(null);
        return user;
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request == null
                || !StringUtils.hasText(request.nickname())
                || !StringUtils.hasText(request.account())
                || !StringUtils.hasText(request.phone())
                || !StringUtils.hasText(request.password())
                || !StringUtils.hasText(request.confirmPassword())) {
            throw new ResponseStatusException(BAD_REQUEST, "请完整填写注册信息");
        }
        if (request.nickname().trim().length() < 2 || request.nickname().trim().length() > 32) {
            throw new ResponseStatusException(BAD_REQUEST, "昵称长度需要为 2-32 个字符");
        }
        if (!request.account().trim().matches("[A-Za-z0-9_]{4,32}")) {
            throw new ResponseStatusException(BAD_REQUEST, "账号需要为 4-32 位字母、数字或下划线");
        }
        if (!request.phone().trim().matches("[0-9+()\\- ]{6,24}")) {
            throw new ResponseStatusException(BAD_REQUEST, "请输入有效的手机号");
        }
        if (request.password().length() < 8 || request.password().length() > 72) {
            throw new ResponseStatusException(BAD_REQUEST, "密码长度需要为 8-72 位");
        }
        if (!request.password().equals(request.confirmPassword())) {
            throw new ResponseStatusException(BAD_REQUEST, "两次输入的密码不一致");
        }
    }
}
