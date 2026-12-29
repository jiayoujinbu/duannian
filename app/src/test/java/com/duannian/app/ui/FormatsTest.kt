package com.duannian.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatsTest {
    @Test
    fun 大字句子在合适的地方换行() {
        assertEquals("看见了，就放下。\n回到你正在做的事。", quoteLines("看见了，就放下。回到你正在做的事。"))
        assertEquals("断念不是压抑，\n是松开。", quoteLines("断念不是压抑，是松开。"))
        assertEquals("念起即断", quoteLines("念起即断"))
        assertEquals("放下。", quoteLines("放下。"))
    }
}
