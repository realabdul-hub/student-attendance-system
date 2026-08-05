package com.example.demo1;

import com.example.demo1.util.DateUtil;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DateUtilTest {

    @Test
    void parsesAndFormats() {
        assertEquals(LocalDate.of(2026, 8, 5), DateUtil.parse("2026-08-05"));
        assertEquals("05 Aug 2026", DateUtil.format(LocalDate.of(2026, 8, 5)));
        assertNull(DateUtil.parse(""));
        assertNull(DateUtil.parse("not-a-date"));
    }
}
