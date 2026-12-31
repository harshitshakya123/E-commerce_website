package com.learn.mycart.entities;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Unit tests verifying business logic for the Product entity,
 * specifically discount calculations and field integrity.
 */
public class ProductTest {

    @Test
    public void testPriceAfterStandardDiscount() {
        Product product = new Product();
        product.setpPrice(100);
        product.setpDiscount(10); // 10% off $100 = $10 discount -> $90
        assertEquals(90, product.getPriceAfterApplyDiscount());
    }

    @Test
    public void testPriceAfterZeroDiscount() {
        Product product = new Product();
        product.setpPrice(250);
        product.setpDiscount(0);
        assertEquals(250, product.getPriceAfterApplyDiscount());
    }

    @Test
    public void testPriceAfterFullDiscount() {
        Product product = new Product();
        product.setpPrice(150);
        product.setpDiscount(100);
        assertEquals(0, product.getPriceAfterApplyDiscount());
    }

    @Test
    public void testPriceAfterFractionalDiscountCalculation() {
        Product product = new Product();
        product.setpPrice(99);
        product.setpDiscount(15); // 15% of 99 = 14.85 -> truncated to 14 -> 99 - 14 = 85
        assertEquals(85, product.getPriceAfterApplyDiscount());
    }

    @Test
    public void testProductAttributesAndCategoryAssociation() {
        Category category = new Category();
        category.setCategoryId(1);
        category.setCategoryTitle("Laptops");
        category.setCategoryDescriptioin("Portable computers");

        Product product = new Product("MacBook Air", "Apple Silicon laptop", "laptop.png", 1200, 5, 20, category);

        assertEquals("MacBook Air", product.getpName());
        assertEquals("Apple Silicon laptop", product.getpDesc());
        assertEquals("laptop.png", product.getpPhoto());
        assertEquals(1200, product.getpPrice());
        assertEquals(5, product.getpDiscount());
        assertEquals(20, product.getpQuantity());
        assertNotNull(product.getCategory());
        assertEquals("Laptops", product.getCategory().getCategoryTitle());
    }

    @Test
    public void testSettersAndGetters() {
        Product p = new Product();
        p.setPid(42);
        p.setpName("Headphones");
        p.setpDesc("Noise cancelling");
        p.setpPhoto("headphone.jpg");
        p.setpPrice(300);
        p.setpDiscount(20);
        p.setpQuantity(15);

        assertEquals(42, p.getPid());
        assertEquals("Headphones", p.getpName());
        assertEquals(240, p.getPriceAfterApplyDiscount());
        assertTrue(p.toString().contains("Headphones"));
    }
}
