package com.fenglin.springboottest.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fenglin.springboottest.common.Result;
import com.fenglin.springboottest.common.Validators;
import com.fenglin.springboottest.controller.dto.AdminUserVO;
import com.fenglin.springboottest.controller.dto.PasswordRequest;
import com.fenglin.springboottest.controller.dto.PermissionRequest;
import com.fenglin.springboottest.entity.QuestAccept;
import com.fenglin.springboottest.entity.RealmSignup;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.mapper.QuestAcceptMapper;
import com.fenglin.springboottest.mapper.RealmSignupMapper;
import com.fenglin.springboottest.service.AdminGuard;
import com.fenglin.springboottest.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台管理 · 修士账号（用户管理）。
 * <p>支持查看账号列表与统计、改昵称、重置密码、删除账号（连同其报名/接取记录）。
 * 管理员账号本身不可删除。</p>
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private RealmSignupMapper signupMapper;

    @Autowired
    private QuestAcceptMapper acceptMapper;

    @Autowired
    private AdminGuard adminGuard;

    /** 账号列表（附带积分 / 接取数 / 报名数） */
    @GetMapping("/list")
    public Result<List<AdminUserVO>> list(
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }

        var q = Wrappers.<User>lambdaQuery().orderByAsc(User::getId);
        String k = keyword == null ? "" : keyword.trim();
        if (!k.isEmpty()) {
            q.and(w -> w.like(User::getUsername, k).or().like(User::getNickname, k));
        }
        List<User> users = userService.list(q);

        Map<String, Integer> realmCounts = new HashMap<>();
        Map<String, Integer> realmPoints = new HashMap<>();
        for (Map<String, Object> row : signupMapper.countByUser()) {
            String name = String.valueOf(row.get("username"));
            realmCounts.put(name, toInt(row.get("cnt")));
            realmPoints.put(name, toInt(row.get("pts")));
        }
        Map<String, Integer> questCounts = new HashMap<>();
        Map<String, Integer> pointsMap = new HashMap<>();
        for (Map<String, Object> row : acceptMapper.statsByUser()) {
            String name = String.valueOf(row.get("username"));
            questCounts.put(name, toInt(row.get("cnt")));
            pointsMap.put(name, toInt(row.get("pts")));
        }

        List<AdminUserVO> list = new ArrayList<>();
        for (User u : users) {
            AdminUserVO vo = new AdminUserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setNickname(u.getNickname());
            vo.setAvatar(u.getAvatar());
            vo.setCreatedAt(u.getCreatedAt());
            // 总积分 = 已确认完成的任务积分 + 已确认完成的秘境积分
            vo.setPoints(pointsMap.getOrDefault(u.getUsername(), 0)
                    + realmPoints.getOrDefault(u.getUsername(), 0));
            vo.setQuestCount(questCounts.getOrDefault(u.getUsername(), 0));
            vo.setRealmCount(realmCounts.getOrDefault(u.getUsername(), 0));
            vo.setAdmin(adminGuard.isAdmin(u.getUsername()));
            vo.setPermission(u.getPermission() == null ? 1 : u.getPermission());
            list.add(vo);
        }
        return Result.ok(list);
    }

    /** 修改昵称 */
    @PutMapping("/{id}")
    public Result<AdminUserVO> rename(@PathVariable Long id, @RequestBody User body, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        User old = userService.getById(id);
        if (old == null) {
            return Result.fail(404, "账号不存在，可能已被删除");
        }
        String nickname = body == null || body.getNickname() == null ? "" : body.getNickname().trim();
        String err = Validators.text(nickname, "昵称", 64);
        if (err != null) {
            return Result.fail(400, err);
        }
        User patch = new User();
        patch.setId(id);
        patch.setNickname(nickname);
        userService.updateById(patch);

        AdminUserVO vo = new AdminUserVO();
        vo.setId(old.getId());
        vo.setUsername(old.getUsername());
        vo.setNickname(nickname);
        vo.setAvatar(old.getAvatar());
        vo.setCreatedAt(old.getCreatedAt());
        vo.setAdmin(adminGuard.isAdmin(old.getUsername()));
        vo.setPermission(old.getPermission() == null ? 1 : old.getPermission());
        return Result.ok(vo);
    }

    /** 清除修士头像，恢复昵称首字默认头像（含管理员账号，便于违规图片清理）。 */
    @DeleteMapping("/{id}/avatar")
    public Result<Void> removeAvatar(@PathVariable Long id, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        if (!userService.update(Wrappers.<User>lambdaUpdate()
                .eq(User::getId, id).set(User::getAvatar, null))) {
            return userService.getById(id) == null
                    ? Result.fail(404, "账号不存在，可能已被删除")
                    : Result.fail(500, "头像清除失败，请稍后重试");
        }
        return Result.ok();
    }

    /** 重置密码（管理员操作，无需旧密码） */
    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestBody PasswordRequest body,
                                      HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        User old = userService.getById(id);
        if (old == null) {
            return Result.fail(404, "账号不存在，可能已被删除");
        }
        String pw = body == null || body.getPassword() == null ? "" : body.getPassword().trim();
        if (pw.length() < 6 || pw.length() > 20) {
            return Result.fail(400, "新密码需 6-20 位");
        }
        User patch = new User();
        patch.setId(id);
        // 明文存储（需求要求，演示项目不做加密）
        patch.setPassword(pw);
        userService.updateById(patch);
        return Result.ok();
    }

    /**
     * 切换账号权限（0 管理员 / 1 默认）。
     * 不允许收回当前登录管理员自己的权限，避免把自己锁在后台外。
     */
    @PutMapping("/{id}/permission")
    public Result<AdminUserVO> changePermission(@PathVariable Long id,
                                                @RequestBody PermissionRequest body,
                                                HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        User old = userService.getById(id);
        if (old == null) {
            return Result.fail(404, "账号不存在，可能已被删除");
        }
        int permission = body == null ? -1 : (body.getPermission() == null ? -1 : body.getPermission());
        if (permission != 0 && permission != 1) {
            return Result.fail(400, "权限值只能是 0（管理员）或 1（默认）");
        }
        User me = adminGuard.currentAdmin(request);
        if (me != null && me.getId().equals(old.getId()) && permission != 0) {
            return Result.fail(400, "不能收回自己当前账号的管理员权限");
        }
        User patch = new User();
        patch.setId(id);
        patch.setPermission(permission);
        userService.updateById(patch);

        AdminUserVO vo = new AdminUserVO();
        vo.setId(old.getId());
        vo.setUsername(old.getUsername());
        vo.setNickname(old.getNickname());
        vo.setCreatedAt(old.getCreatedAt());
        vo.setPermission(permission);
        vo.setAdmin(permission == 0);
        return Result.ok(vo);
    }

    /** 删除账号（连同报名 / 接取记录一起清理） */
    @DeleteMapping("/{id}")
    @Transactional
    public Result<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        Result<Void> auth = adminGuard.check(request);
        if (auth != null) {
            return Result.fail(auth.getCode(), auth.getMessage());
        }
        User old = userService.getById(id);
        if (old == null) {
            return Result.fail(404, "账号不存在，可能已被删除");
        }
        if (adminGuard.isAdmin(old.getUsername())) {
            return Result.fail(403, "管理员账号不可删除");
        }
        String username = old.getUsername();
        signupMapper.delete(Wrappers.<RealmSignup>lambdaQuery().eq(RealmSignup::getUsername, username));
        acceptMapper.delete(Wrappers.<QuestAccept>lambdaQuery().eq(QuestAccept::getUsername, username));
        userService.removeById(id);
        return Result.ok();
    }

    private int toInt(Object o) {
        return o instanceof Number ? ((Number) o).intValue() : 0;
    }
}
