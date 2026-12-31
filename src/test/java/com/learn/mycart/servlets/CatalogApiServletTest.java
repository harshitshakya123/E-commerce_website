package com.learn.mycart.servlets;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying JSON sanitization and utility logic of CatalogApiServlet.
 */
public class CatalogApiServletTest {

    @Test
    public void testEscapeJsonNormalString() {
        String input = "Standard Product Name";
        assertEquals("Standard Product Name", CatalogApiServlet.escapeJson(input));
    }

    @Test
    public void testEscapeJsonSpecialCharacters() {
        String input = "Product with \"quotes\", \\backslashes\\, \n newline and \t tab";
        String escaped = CatalogApiServlet.escapeJson(input);
        assertTrue(escaped.contains("\\\"quotes\\\""));
        assertTrue(escaped.contains("\\\\backslashes\\\\"));
        assertTrue(escaped.contains("\\n"));
        assertTrue(escaped.contains("\\t"));
    }

    @Test
    public void testEscapeJsonNullInput() {
        assertEquals("", CatalogApiServlet.escapeJson(null));
    }
}
