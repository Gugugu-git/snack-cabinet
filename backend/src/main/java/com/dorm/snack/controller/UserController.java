package com.dorm.snack.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dorm.snack.common.ApiResponse;
import com.dorm.snack.dto.RegisterRequest;
import com.dorm.snack.entity.DormMember;
import com.dorm.snack.entity.User;
import com.dorm.snack.mapper.DormMemberMapper;
import com.dorm.snack.mapper.UserMapper;
import com.dorm.snack.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "12 用户", description = "管理端用户查询")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserMapper userMapper;
    private final DormMemberMapper dormMemberMapper;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Operation(summary = "用户列表")
    @GetMapping
    public ApiResponse<List<User>> list() {
        return ApiResponse.ok(userMapper.selectList(new LambdaQueryWrapper<User>().orderByAsc(User::getId)));
    }

    @Operation(summary = "新增宿舍股东成员")
    @PostMapping("/shareholder")
    public ApiResponse<User> addShareholder(@RequestBody RegisterRequest req) {
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setNickname(req.getNickname());
        user.setPhone(req.getPhone());
        user.setRole("SHAREHOLDER");
        user.setDormId(req.getDormId());
        user.setStatus(1);
        user.setDeleted(0);
        userMapper.insert(user);

        DormMember member = new DormMember();
        member.setDormId(req.getDormId());
        member.setUserId(user.getId());
        member.setShareRatio(java.math.BigDecimal.ZERO);
        dormMemberMapper.insert(member);
        return ApiResponse.ok("成员已添加", user);
    }
}
