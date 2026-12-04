package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** 后台表单校验单测（纯逻辑，不依赖 Spring / DB）。 */
class ValidatorsTest {

    @Test
    void 必填文本校验() {
        assertNull(Validators.text("石昊", "名称", 10));
        assertNull(Validators.text("  石昊  ", "名称", 10), "去空格后判断长度");
        assertEquals("名称不能为空", Validators.text(null, "名称", 10));
        assertEquals("名称不能为空", Validators.text("   ", "名称", 10));
        assertEquals("名称不能超过 3 个字符", Validators.text("abcd", "名称", 3));
    }

    @Test
    void 选填文本校验() {
        assertNull(Validators.optionalText(null, "简介", 5));
        assertNull(Validators.optionalText("abc", "简介", 5));
        assertEquals("简介不能超过 3 个字符", Validators.optionalText("abcd", "简介", 3));
    }

    @Test
    void 候选值校验() {
        List<String> grades = List.of("绝世", "绝顶", "一流");
        assertNull(Validators.oneOf("绝世", "品阶", grades));
        assertNull(Validators.oneOf(" 绝顶 ", "品阶", grades), "trim 后匹配");
        assertEquals("品阶不能为空", Validators.oneOf(null, "品阶", grades));
        assertEquals("品阶只能是：绝世 / 绝顶 / 一流", Validators.oneOf("未知", "品阶", grades));
    }

    @Test
    void 小数区间校验() {
        assertNull(Validators.range((Double) null, 0, 10, "评分"));
        assertNull(Validators.range(5.5, 0, 10, "评分"));
        assertNull(Validators.range(0.0, 0, 10, "评分"), "边界含等号");
        assertNull(Validators.range(10.0, 0, 10, "评分"));
        assertEquals("评分需要在 0-10 之间", Validators.range(10.1, 0, 10, "评分"));
        assertEquals("评分需要在 0.5-1.5 之间", Validators.range(0.4, 0.5, 1.5, "评分"));
    }

    @Test
    void 整数区间校验() {
        assertNull(Validators.range((Integer) null, 0, 17, "境界"));
        assertNull(Validators.range(0, 0, 17, "境界"));
        assertNull(Validators.range(17, 0, 17, "境界"));
        assertEquals("境界需要在 0-17 之间", Validators.range(18, 0, 17, "境界"));
        assertEquals("境界需要在 0-17 之间", Validators.range(-1, 0, 17, "境界"));
    }
}
