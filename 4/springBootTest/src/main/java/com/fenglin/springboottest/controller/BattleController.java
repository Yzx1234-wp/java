package com.fenglin.springboottest.controller;

import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.service.BattleService;
import com.fenglin.springboottest.service.TokenStore;
import com.fenglin.springboottest.service.UserService;
import com.fenglin.springboottest.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 大荒斗法接口。全部需登录（Bearer token）。
 */
@RestController
@RequestMapping("/api/battle")
public class BattleController {

    @Autowired
    private BattleService battleService;

    @Autowired
    private TokenStore tokenStore;

    @Autowired
    private UserService userService;

    /** 斗法大厅：对手图鉴 + 我的战力面板 + 战绩统计 */
    @GetMapping("/lobby")
    public Result<Map<String, Object>> lobby(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        return Result.ok(battleService.lobby(username));
    }

    /** 开战：body {"oppId":"wolf"} */
    @PostMapping("/start")
    public Result<Map<String, Object>> start(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        String oppId = body == null || body.get("oppId") == null ? null : String.valueOf(body.get("oppId"));
        if (oppId == null || oppId.isBlank() || "null".equals(oppId)) {
            return Result.fail(400, "请选择对手");
        }
        try {
            return Result.ok(battleService.start(username, oppId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 使用技能：body {"skillId":"normal|weapon|gongfa:1"} */
    @PostMapping("/skill")
    public Result<Map<String, Object>> skill(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        String skillId = body == null || body.get("skillId") == null ? null : String.valueOf(body.get("skillId"));
        if (skillId == null || skillId.isBlank()) {
            return Result.fail(400, "请选择技能");
        }
        try {
            return Result.ok(battleService.skill(username, skillId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 战斗中使用丹药：body {"itemId":3}（真实消耗背包丹药） */
    @PostMapping("/pill")
    public Result<Map<String, Object>> pill(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestBody Map<String, Object> body) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        Long itemId = body == null || body.get("itemId") == null ? null
                : Long.valueOf(String.valueOf(body.get("itemId")));
        if (itemId == null) {
            return Result.fail(400, "请选择丹药");
        }
        try {
            return Result.ok(battleService.pill(username, itemId));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 逃跑 */
    @PostMapping("/flee")
    public Result<Map<String, Object>> flee(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        try {
            return Result.ok(battleService.flee(username));
        } catch (IllegalArgumentException e) {
            return Result.fail(400, e.getMessage());
        }
    }

    /** 当前战斗会话（断线重连；无会话返回 status=NONE） */
    @GetMapping("/state")
    public Result<Map<String, Object>> state(
            @RequestHeader(value = "Authorization", required = false) String auth) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        return Result.ok(battleService.state(username));
    }

    /** 战绩列表（最近 N 场） */
    @GetMapping("/logs")
    public Result<List<Map<String, Object>>> logs(
            @RequestHeader(value = "Authorization", required = false) String auth,
            @RequestParam(value = "limit", defaultValue = "10") int limit) {
        String username = currentUsername(auth);
        if (username == null) {
            return Result.fail(401, "请先登录后再斗法");
        }
        return Result.ok(battleService.logs(username, limit));
    }

    /* ===== 私有辅助 ===== */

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
