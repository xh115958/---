package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.TasteUpdateRequest;
import com.campus.dish.dto.TasteVO;
import com.campus.dish.dto.UpdateProfileRequest;
import com.campus.dish.dto.UserStatsVO;
import com.campus.dish.dto.UserVO;
import com.campus.dish.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "用户")
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Operation(summary = "我的口味画像（辣度、价格区间、偏好标签）")
    @GetMapping("/me/taste")
    public Result<TasteVO> taste() {
        return Result.ok(userService.getTaste());
    }

    @Operation(summary = "修改口味画像")
    @PutMapping("/me/taste")
    public Result<TasteVO> updateTaste(@Valid @RequestBody TasteUpdateRequest request) {
        return Result.ok(userService.updateTaste(request), "口味画像已更新");
    }

    @Operation(summary = "修改昵称、头像、手机号")
    @PutMapping("/me")
    public Result<UserVO> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return Result.ok(userService.updateProfile(request), "资料已更新");
    }

    @Operation(summary = "我的评价数、收藏数、平均打分")
    @GetMapping("/me/stats")
    public Result<UserStatsVO> stats() {
        return Result.ok(userService.stats());
    }
}