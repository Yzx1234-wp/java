package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 通用返回包装单测。 */
class ResultTest {

    @Test
    void ok带数据() {
        Result<String> r = Result.ok("数据");
        assertEquals(0, r.getCode());
        assertEquals("success", r.getMessage());
        assertEquals("数据", r.getData());
    }

    @Test
    void ok不带数据() {
        Result<Void> r = Result.ok();
        assertEquals(0, r.getCode());
        assertNull(r.getData());
    }

    @Test
    void fail默认业务码() {
        Result<Void> r = Result.fail("出错了");
        assertEquals(1, r.getCode(), "默认业务码 1");
        assertEquals("出错了", r.getMessage());
        assertNull(r.getData());
    }

    @Test
    void fail自定义码() {
        Result<Void> r = Result.fail(409, "已存在");
        assertEquals(409, r.getCode());
        assertEquals("已存在", r.getMessage());
    }
}
