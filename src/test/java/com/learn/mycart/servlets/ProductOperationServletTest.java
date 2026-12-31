package com.learn.mycart.servlets;

import static org.junit.Assert.*;

import org.junit.Test;

import com.learn.mycart.entities.User;

public class ProductOperationServletTest {

    @Test
    public void onlyAdminsAreAccepted() {
        User user = new User();
        user.setUserType("normal");
        assertFalse(ProductOperationServlet.isAdmin(null));
        assertFalse(ProductOperationServlet.isAdmin(user));
        user.setUserType("admin");
        assertTrue(ProductOperationServlet.isAdmin(user));
    }

    @Test
    public void uploadNamesCannotLeaveTheTargetFolder() {
        assertEquals("shell.jsp", ProductOperationServlet.safeFileName("../../shell.jsp"));
        assertEquals("a.png", ProductOperationServlet.safeFileName("C:\\temp\\a.png"));
        assertEquals("upload..", ProductOperationServlet.safeFileName(".."));
        assertEquals("upload", ProductOperationServlet.safeFileName(null));
    }
}
