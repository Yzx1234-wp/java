package com.fenglin.springboottest.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** 记录完成状态单测。 */
class RecordStatusTest {

    @Test
    void 常量值() {
        assertEquals("PENDING", RecordStatus.PENDING);
        assertEquals("COMPLETED", RecordStatus.COMPLETED);
    }

    @Test
    void 已完成判定() {
        assertTrue(RecordStatus.isCompleted("COMPLETED"));
        assertTrue(RecordStatus.isCompleted("completed"), "忽略大小写");
        assertTrue(RecordStatus.isCompleted("  COMPLETED  "), "去空格");
    }

    @Test
    void 非完成一律视为待完成() {
        assertFalse(RecordStatus.isCompleted("PENDING"));
        assertFalse(RecordStatus.isCompleted("xxx"));
        assertFalse(RecordStatus.isCompleted(""));
        assertFalse(RecordStatus.isCompleted(null));
    }

    @Test
    void 归一化() {
        assertEquals("COMPLETED", RecordStatus.normalize("completed"));
        assertEquals("PENDING", RecordStatus.normalize("PENDING"));
        assertEquals("PENDING", RecordStatus.normalize(null));
        assertEquals("PENDING", RecordStatus.normalize("乱写的"));
    }
}
