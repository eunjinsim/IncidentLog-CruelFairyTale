package game.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class KoreanTest {
    @Test
    void 받침에_따라_을_를을_고른다() {
        assertEquals("신데렐라를", Korean.eulReul("신데렐라"));
        assertEquals("아나스타샤를", Korean.eulReul("아나스타샤"));
        assertEquals("드리젤라를", Korean.eulReul("드리젤라"));
        assertEquals("왕자를", Korean.eulReul("왕자"));
        assertEquals("계모님을", Korean.eulReul("계모님"));
    }
}
