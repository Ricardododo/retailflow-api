package com.retailflow.infrastructure.adapter.in.web;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebPackageStructureTest {

    @Test
    void productControllerShouldResideInWebAdapterPackage() {
        assertEquals(
                "com.retailflow.infrastructure.adapter.in.web",
                ProductController.class.getPackageName()
        );
    }
}
