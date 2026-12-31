package com.learn.mycart.entities;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying User entity state, constructor logic, and role assignments.
 */
public class UserTest {

    @Test
    public void testUserParameterizedConstructor() {
        User user = new User(1, "Alice", "alice@example.com", "secret123", "1234567890", "alice.png", "123 Main St", "normal");
        assertEquals(1, user.getUserId());
        assertEquals("Alice", user.getUserName());
        assertEquals("alice@example.com", user.getUserEmail());
        assertEquals("secret123", user.getUserPassword());
        assertEquals("1234567890", user.getUserPhone());
        assertEquals("alice.png", user.getUserPic());
        assertEquals("123 Main St", user.getUserAddress());
        assertEquals("normal", user.getUserType());
    }

    @Test
    public void testUserAdminRoleAndSetters() {
        User user = new User();
        user.setUserId(2);
        user.setUserName("AdminUser");
        user.setUserEmail("admin@example.com");
        user.setUserPassword("adminPass");
        user.setUserPhone("0987654321");
        user.setUserPic("admin.png");
        user.setUserAddress("HQ Suite 1");
        user.setUserType("admin");

        assertEquals("admin", user.getUserType());
        assertTrue(user.toString().contains("AdminUser"));
        assertTrue(user.toString().contains("admin@example.com"));
    }
}
