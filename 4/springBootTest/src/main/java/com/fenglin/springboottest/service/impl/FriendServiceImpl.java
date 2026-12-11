package com.fenglin.springboottest.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.fenglin.springboottest.entity.ChatMessage;
import com.fenglin.springboottest.entity.Friend;
import com.fenglin.springboottest.entity.FriendRequest;
import com.fenglin.springboottest.entity.User;
import com.fenglin.springboottest.mapper.ChatMessageMapper;
import com.fenglin.springboottest.mapper.FriendMapper;
import com.fenglin.springboottest.mapper.FriendRequestMapper;
import com.fenglin.springboottest.mapper.UserMapper;
import com.fenglin.springboottest.service.FriendService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 「大荒交友录」实现。
 * 仅依赖 Mapper 层计算积分，避免与 Quest/Shop 服务形成循环依赖。
 */
@Service
public class FriendServiceImpl implements FriendService {

    @Autowired
    private FriendMapper friendMapper;

    @Autowired
    private FriendRequestMapper requestMapper;

    @Autowired
    private ChatMessageMapper chatMapper;

    @Autowired
    private UserMapper userMapper;

    /* ===== 好友 ===== */

    @Override
    public List<Map<String, Object>> searchUsers(String keyword, String me) {
        String k = keyword == null ? "" : keyword.trim();
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<User> q =
                Wrappers.<User>lambdaQuery().ne(User::getUsername, me);
        if (!k.isEmpty()) {
            q.and(w -> w.like(User::getUsername, k).or().like(User::getNickname, k));
        }
        q.last("LIMIT 30");
        List<User> users = userMapper.selectList(q);
        List<Map<String, Object>> out = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname() == null || u.getNickname().isBlank() ? u.getUsername() : u.getNickname());
            m.put("avatar", u.getAvatar());
            m.put("isFriend", isFriend(u.getUsername(), me));
            FriendRequest req = findRequest(u.getUsername(), me);
            m.put("requestStatus", req == null ? null : req.getStatus());
            m.put("requestId", req == null ? null : req.getId());
            m.put("requestDir", req == null ? null : (req.getFromUser().equals(me) ? "OUT" : "IN"));
            out.add(m);
        }
        return out;
    }

    @Override
    public void sendRequest(String to, String me) {
        if (to == null || to.isBlank() || to.equals(me)) {
            throw new IllegalArgumentException("不能添加自己为好友");
        }
        User target = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, to));
        if (target == null) {
            throw new IllegalArgumentException("修士「" + to + "」不存在");
        }
        if (isFriend(to, me)) {
            throw new IllegalArgumentException("你们已经是好友了");
        }
        FriendRequest exist = findRequest(to, me);
        if (exist == null) {
            exist = new FriendRequest();
            exist.setFromUser(me);
            exist.setToUser(to);
            exist.setStatus(FriendRequest.PENDING);
            requestMapper.insert(exist);
        } else if (exist.getStatus().equals(FriendRequest.DECLINED)
                || exist.getStatus().equals(FriendRequest.ACCEPTED)) {
            // 拒绝后可重新申请；已通过不该走到这里（前面已拦截），兜底重置
            exist.setFromUser(me);
            exist.setToUser(to);
            exist.setStatus(FriendRequest.PENDING);
            exist.setCreatedAt(LocalDateTime.now());
            requestMapper.updateById(exist);
        } else if (exist.getFromUser().equals(me)) {
            throw new IllegalArgumentException("已发送过申请，等待对方通过");
        } else {
            throw new IllegalArgumentException("对方已向你发起好友申请，请在「收到的申请」里处理");
        }
    }

    @Override
    public Map<String, Object> myRequests(String me) {
        List<Map<String, Object>> incoming = new ArrayList<>();
        for (FriendRequest r : requestMapper.selectList(Wrappers.<FriendRequest>lambdaQuery()
                .eq(FriendRequest::getToUser, me)
                .eq(FriendRequest::getStatus, FriendRequest.PENDING)
                .orderByDesc(FriendRequest::getId))) {
            incoming.add(requestVO(r, me));
        }
        List<Map<String, Object>> outgoing = new ArrayList<>();
        for (FriendRequest r : requestMapper.selectList(Wrappers.<FriendRequest>lambdaQuery()
                .eq(FriendRequest::getFromUser, me)
                .eq(FriendRequest::getStatus, FriendRequest.PENDING)
                .orderByDesc(FriendRequest::getId))) {
            outgoing.add(requestVO(r, me));
        }
        return Map.of("incoming", incoming, "outgoing", outgoing);
    }

    @Override
    public void acceptRequest(Long requestId, String me) {
        FriendRequest req = requestMapper.selectById(requestId);
        if (req == null || !req.getToUser().equals(me)) {
            throw new IllegalArgumentException("申请不存在或不属于你");
        }
        if (!req.getStatus().equals(FriendRequest.PENDING)) {
            throw new IllegalArgumentException("该申请已处理过");
        }
        req.setStatus(FriendRequest.ACCEPTED);
        requestMapper.updateById(req);
        addFriendRow(req.getFromUser(), req.getToUser());
        addFriendRow(req.getToUser(), req.getFromUser());
    }

    @Override
    public void declineRequest(Long requestId, String me) {
        FriendRequest req = requestMapper.selectById(requestId);
        if (req == null || !req.getToUser().equals(me)) {
            throw new IllegalArgumentException("申请不存在或不属于你");
        }
        req.setStatus(FriendRequest.DECLINED);
        requestMapper.updateById(req);
    }

    @Override
    public List<Map<String, Object>> myFriends(String me) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Friend f : friendMapper.selectList(Wrappers.<Friend>lambdaQuery()
                .eq(Friend::getOwner, me)
                .orderByAsc(Friend::getId))) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("username", f.getFriend());
            User u = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, f.getFriend()));
            m.put("nickname", u == null || u.getNickname() == null || u.getNickname().isBlank()
                    ? f.getFriend() : u.getNickname());
            m.put("avatar", u == null ? null : u.getAvatar());
            out.add(m);
        }
        return out;
    }

    @Override
    public void removeFriend(String friend, String me) {
        friendMapper.delete(Wrappers.<Friend>lambdaQuery().eq(Friend::getOwner, me).eq(Friend::getFriend, friend));
        friendMapper.delete(Wrappers.<Friend>lambdaQuery().eq(Friend::getOwner, friend).eq(Friend::getFriend, me));
    }

    /* ===== 聊天 ===== */

    @Override
    public Long sendMessage(String to, String content, String me) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("消息内容不能为空");
        }
        if (content.length() > 500) {
            throw new IllegalArgumentException("消息最长 500 字");
        }
        if (!isFriend(to, me)) {
            throw new IllegalArgumentException("只能给好友发消息");
        }
        ChatMessage msg = new ChatMessage();
        msg.setSender(me);
        msg.setReceiver(to);
        msg.setContent(content.trim());
        msg.setIsRead(0);
        chatMapper.insert(msg);
        return msg.getId();
    }

    @Override
    public List<Map<String, Object>> chatHistory(String friend, Long afterId, String me) {
        if (!isFriend(friend, me)) {
            throw new IllegalArgumentException("只能查看与好友的聊天");
        }
        List<ChatMessage> list = chatMapper.selectList(Wrappers.<ChatMessage>lambdaQuery()
                // ⚠ 嵌套 and() 里再用 and().or().and() 会被 MP 吞掉 or()（实测生成 AND AND），
                //    这里平铺写法：k = S1 AND R1 OR S2 AND R2（AND 优先级高于 OR，语义正确）
                .and(k -> k.eq(ChatMessage::getSender, me).eq(ChatMessage::getReceiver, friend)
                        .or()
                        .eq(ChatMessage::getSender, friend).eq(ChatMessage::getReceiver, me))
                .gt(afterId != null && afterId > 0, ChatMessage::getId, afterId)
                .orderByAsc(ChatMessage::getId)
                .last("LIMIT 200"));
        // 对方发来的消息标记已读
        chatMapper.update(Wrappers.<ChatMessage>lambdaUpdate()
                .eq(ChatMessage::getSender, friend)
                .eq(ChatMessage::getReceiver, me)
                .eq(ChatMessage::getIsRead, 0)
                .set(ChatMessage::getIsRead, 1));
        List<Map<String, Object>> out = new ArrayList<>();
        for (ChatMessage msg : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", msg.getId());
            m.put("sender", msg.getSender());
            m.put("receiver", msg.getReceiver());
            m.put("content", msg.getContent());
            m.put("mine", msg.getSender().equals(me));
            m.put("createdAt", msg.getCreatedAt() == null ? null : msg.getCreatedAt().toString());
            out.add(m);
        }
        return out;
    }

    @Override
    public Map<String, Long> unreadCounts(String me) {
        Map<String, Long> out = new HashMap<>();
        for (Map<String, Object> row : chatMapper.unreadByFriend(me)) {
            Object friend = row.get("friend");
            Object cnt = row.get("cnt");
            if (friend != null) {
                out.put(String.valueOf(friend), cnt instanceof Number ? ((Number) cnt).longValue() : 0L);
            }
        }
        return out;
    }

    /* ===== 私有辅助 ===== */

    private boolean isFriend(String other, String me) {
        return friendMapper.selectCount(Wrappers.<Friend>lambdaQuery()
                .eq(Friend::getOwner, me)
                .eq(Friend::getFriend, other)) > 0;
    }

    private void addFriendRow(String owner, String friend) {
        if (friendMapper.selectCount(Wrappers.<Friend>lambdaQuery()
                .eq(Friend::getOwner, owner).eq(Friend::getFriend, friend)) == 0) {
            Friend f = new Friend();
            f.setOwner(owner);
            f.setFriend(friend);
            friendMapper.insert(f);
        }
    }

    private FriendRequest findRequest(String other, String me) {
        List<FriendRequest> list = requestMapper.selectList(Wrappers.<FriendRequest>lambdaQuery()
                // ⚠ 同 chatHistory：嵌套 and().or().and() 会吞掉 or()，平铺写法
                .and(k -> k.eq(FriendRequest::getFromUser, me).eq(FriendRequest::getToUser, other)
                        .or()
                        .eq(FriendRequest::getFromUser, other).eq(FriendRequest::getToUser, me))
                .orderByDesc(FriendRequest::getId)
                .last("LIMIT 1"));
        return list.isEmpty() ? null : list.get(0);
    }

    private Map<String, Object> requestVO(FriendRequest r, String me) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("status", r.getStatus());
        m.put("dir", r.getFromUser().equals(me) ? "OUT" : "IN");
        m.put("createdAt", r.getCreatedAt() == null ? null : r.getCreatedAt().toString());
        if (r.getFromUser().equals(me)) {
            m.put("user", r.getToUser());
            m.put("userNickname", nicknameOf(r.getToUser()));
            m.put("userAvatar", avatarOf(r.getToUser()));
        } else {
            m.put("user", r.getFromUser());
            m.put("userNickname", nicknameOf(r.getFromUser()));
            m.put("userAvatar", avatarOf(r.getFromUser()));
        }
        return m;
    }

    private String avatarOf(String username) {
        User u = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        return u == null ? null : u.getAvatar();
    }

    private String nicknameOf(String username) {
        User u = userMapper.selectOne(Wrappers.<User>lambdaQuery().eq(User::getUsername, username));
        return u == null || u.getNickname() == null || u.getNickname().isBlank() ? username : u.getNickname();
    }
}
