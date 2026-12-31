package com.learn.mycart.filter;

import static org.junit.Assert.*;

import org.junit.Test;

public class ObservabilityFilterTest {

    @Test
    public void emptyServletPathIsReportedAsRoot() {
        assertEquals("/", ObservabilityFilter.normalizePath(""));
        assertEquals("/api", ObservabilityFilter.normalizePath("/api"));
    }
}
