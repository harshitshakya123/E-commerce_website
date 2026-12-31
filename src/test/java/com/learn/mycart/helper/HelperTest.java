package com.learn.mycart.helper;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying Helper utility methods including text truncation.
 */
public class HelperTest {

    @Test
    public void testGet10WordsWithMoreThanTenWords() {
        String input = "one two three four five six seven eight nine ten eleven twelve";
        String result = Helper.get10Words(input);
        assertEquals("one two three four five six seven eight nine ten ...", result);
    }

    @Test
    public void testGet10WordsWithFewerThanTenWords() {
        String input = "simple short text";
        String result = Helper.get10Words(input);
        assertEquals("simple short text...", result);
    }

    @Test
    public void testGet10WordsWithExactlyTenWords() {
        String input = "one two three four five six seven eight nine ten";
        String result = Helper.get10Words(input);
        assertEquals("one two three four five six seven eight nine ten...", result);
    }
}
