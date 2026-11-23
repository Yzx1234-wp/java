package com.fenglin.springboottest.service;

import java.util.List;
import java.util.Map;
/**
 * 「大荒交友录 · 好友」接口。
 * 好友添加 / 站内聊天。
 */
public interface FriendService {

    /* ===== 好友 ===== */

    /** 按关键词检索修士（账号/昵称），标注 是否好友/申请状态；排除自己 */
    List<Map<String, Object>> searchUsers(String keyword, String me);

    /** 发送好友申请（不可重复、不可加自己、已是好友报错） */
    void sendRequest(String to, String me);

    /** 我的好友申请：incoming 待我处理 / outgoing 我发出的待批 */
    Map<String, Object> myRequests(String me);

    /** 通过好友申请：双方各写一行 friend */
    void acceptRequest(Long requestId, String me);

    /** 拒绝好友申请 */
    void declineRequest(Long requestId, String me);

    /** 好友列表（带昵称与未读消息数） */
    List<Map<String, Object>> myFriends(String me);

    /** 删除好友（双向移除） */
    void removeFriend(String friend, String me);

    /* ===== 聊天 ===== */

    /** 发送私信（仅限好友；返回消息 id） */
    Long sendMessage(String to, String content, String me);

    /** 与某好友的聊天记录（afterId 增量拉取）；同时把对方发给我的消息标记已读 */
    List<Map<String, Object>> chatHistory(String friend, Long afterId, String me);

    /** 各好友未读消息数 */
    Map<String, Long> unreadCounts(String me);
}
