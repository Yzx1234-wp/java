package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.*;

/** 全局异常翻译单测（直接调用 handler 方法，不起 Spring 上下文）。 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void 重名冲突翻译成中文字段名() {
        DuplicateKeyException e = new DuplicateKeyException(
                "Duplicate entry '原始真解' for key 'gongfa.uk_name'");
        Result<Void> r = handler.onDuplicateKey(e);
        assertEquals(409, r.getCode());
        assertEquals("功法名称「原始真解」已存在，请换一个", r.getMessage());
    }

    @Test
    void 人物秘境任务重名各自翻译() {
        assertEquals("人物姓名「石昊」已存在，请换一个",
                handler.onDuplicateKey(new DuplicateKeyException(
                        "Duplicate entry '石昊' for key 'world_character.uk_name'")).getMessage());
        assertEquals("秘境名称「虚神界」已存在，请换一个",
                handler.onDuplicateKey(new DuplicateKeyException(
                        "Duplicate entry '虚神界' for key 'secret_realm.uk_name'")).getMessage());
        assertEquals("任务名称「猎杀」已存在，请换一个",
                handler.onDuplicateKey(new DuplicateKeyException(
                        "Duplicate entry '猎杀' for key 'quest.uk_name'")).getMessage());
        assertEquals("账号「admin」已存在，请换一个",
                handler.onDuplicateKey(new DuplicateKeyException(
                        "Duplicate entry 'admin' for key 'star_user.uk_username'")).getMessage());
    }

    @Test
    void 重复报名与接取有专用文案() {
        Result<Void> realm = handler.onDuplicateKey(new DuplicateKeyException(
                "Duplicate entry '1-admin' for key 'realm_signup.UK_REALM_USER'"));
        assertEquals(409, realm.getCode());
        assertEquals("该账号已报名过此秘境，不能重复报名", realm.getMessage());

        Result<Void> quest = handler.onDuplicateKey(new DuplicateKeyException(
                "Duplicate entry '2-admin' for key 'quest_accept.uk_quest_user'"));
        assertEquals("该账号已接取过此项任务，不能重复接取", quest.getMessage());
    }

    @Test
    void 无法解析的约束冲突走兜底文案() {
        Result<Void> r = handler.onDuplicateKey(new DuplicateKeyException("some weird db error"));
        assertEquals(409, r.getCode());
        assertEquals("数据已存在，请勿重复提交", r.getMessage());
    }

    @Test
    void 未知唯一键映射为通用「内容」() {
        Result<Void> r = handler.onDuplicateKey(new DuplicateKeyException(
                "Duplicate entry 'x' for key 'other_table.uk_other'"));
        assertEquals("内容「x」已存在，请换一个", r.getMessage());
    }

    @Test
    void 数据约束违规() {
        Result<Void> r = handler.onDataIntegrity(new DataIntegrityViolationException("cannot be null"));
        assertEquals(400, r.getCode());
        assertTrue(r.getMessage().contains("必填项"));
    }

    @Test
    void 业务参数异常透传消息() {
        assertEquals("报名名额已满", handler.onIllegalArgument(new IllegalArgumentException("报名名额已满")).getMessage());
        assertEquals("参数不合法", handler.onIllegalArgument(new IllegalArgumentException((String) null)).getMessage());
    }

    @Test
    void 兜底异常不泄露堆栈() {
        Result<Void> r = handler.onException(new RuntimeException("sensitive internal detail"));
        assertEquals(500, r.getCode());
        assertEquals("服务器开小差了，请稍后重试（如持续失败请联系管理员）", r.getMessage());
        assertFalse(r.getMessage().contains("sensitive"), "兜底文案不含异常细节");
    }
}
