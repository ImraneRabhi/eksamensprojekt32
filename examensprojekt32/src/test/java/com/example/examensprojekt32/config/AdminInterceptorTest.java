package com.example.examensprojekt32.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class AdminInterceptorTest {

    private final AdminInterceptor adminInterceptor = new AdminInterceptor();

    @Test
    void redirectsToLoginWhenNotLoggedIn() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/bookings");
        MockHttpServletResponse response = new MockHttpServletResponse();

        boolean allowed = adminInterceptor.preHandle(request, response, new Object());

        assertFalse(allowed);
        assertEquals("/admin/login", response.getRedirectedUrl());
    }

    @Test
    void allowsLoggedInAdmin() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/admin/bookings");
        request.getSession().setAttribute("adminUsername", "behandler");

        boolean allowed = adminInterceptor.preHandle(
                request, new MockHttpServletResponse(), new Object());

        assertTrue(allowed);
    }
}