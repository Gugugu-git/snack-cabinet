package com.dorm.snack.service;

import com.dorm.snack.common.BizException;
import com.dorm.snack.entity.Dorm;
import com.dorm.snack.entity.User;
import com.dorm.snack.dto.LoginRequest;
import com.dorm.snack.dto.RegisterRequest;
import com.dorm.snack.mapper.DormMapper;
import com.dorm.snack.mapper.UserMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.security.JwtUtil;
import com.dorm.snack.security.LoginUser;
import com.dorm.snack.vo.LoginResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final DormMapper dormMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public LoginResponse login(LoginRequest req) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BizException(401, "账号或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BizException(403, "账号已被禁用");
        }
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole(), user.getDormId());
        return new LoginResponse(jwtUtil.generate(loginUser), user);
    }

    public LoginResponse register(RegisterRequest req) {
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, req.getUsername()));
        if (exists != null && exists > 0) {
            throw new BizException("该账号已被注册");
        }
        if (req.getDormId() != null) {
            Dorm dorm = dormMapper.selectById(req.getDormId());
            if (dorm == null) {
                throw new BizException("宿舍不存在");
            }
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname());
        user.setPhone(req.getPhone());
        user.setRole("STUDENT");
        user.setDormId(req.getDormId());
        user.setStatus(1);
        user.setDeleted(0);
        userMapper.insert(user);
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getNickname(), user.getRole(), user.getDormId());
        return new LoginResponse(jwtUtil.generate(loginUser), user);
    }

    public User load(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException(401, "用户不存在");
        }
        return user;
    }
}
