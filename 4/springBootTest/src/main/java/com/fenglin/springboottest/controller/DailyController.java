package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.service.DailyService;
import com.fenglin.springboottest.service.TokenStore;
import com.fenglin.springboottest.service.UserService;
import com.fenglin.springboottest.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 「每日签到 + 日常任务」接口。全部需登录（Bearer token）。
 * <p>签到 / 任务奖励积分计入 earned，与任务、秘境发放同口径。</p>
 */
@RestController
@RequestMapping("/api/daily")
public class DailyController {

    @Autowired
    private DailyService dailyService;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private UserService userService;

    /** 总览：签到状态 + 日常任务列表 + 积分汇总 */
    @GetMapping("/overview")
    public Result<Map<String, Object>> overview(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录");
        }
        return Result.ok(dailyService.overview(username));
    }

    /** 每日签到（今日一次，连续递增奖励） */
    @PostMapping("/checkin")
    public Result<Map<String, Object>> checkin(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再签到");
        }
        try {
            return Result.ok(dailyService.checkin(username));
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 领取日常任务奖励（body: {"code": "comprehend"}） */
    @PostMapping("/claim")
    public Result<Map<String, Object>> claim(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再领取奖励");
        }
        Object raw = body == null ? null : body.get("code");
        if (raw == null || String.valueOf(raw).isBlank()) {
            return Result.fail("缺少任务编码 code");
        }
        try {
            return Result.ok(dailyService.claim(username, String.valueOf(raw).trim()));
        } catch (IllegalArgumentException e) {
            return Result.fail(e.getMessage());
        }
    }

    /** 由 Bearer token 解析当前账号；未登录 / 失效返回 null（TokenStore 不接受 null） */
    private String currentUsername(String auth) {
        String token = parseToken(auth);
        if (token == null || token.isBlank()) {
            return null;
        }
        Long uid = tokenStore.getUserId(token);
        if (uid == null) {
            return null;
        }
        User user = userService.getById(uid);
        return user == null ? null : user.getUsername();
    }

    private String parseToken(String auth) {
        if (auth == null) {
            return null;
        }
        String t = auth.trim();
        if (t.startsWith("Bearer ")) {
            return t.substring(7).trim();
        }
        if (t.startsWith("Bearer")) {
            return t.substring(6).trim();
        }
        return t;
    }
}
