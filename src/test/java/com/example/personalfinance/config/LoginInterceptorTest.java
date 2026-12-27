package com.example.personalfinance.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoginInterceptorTest {

    @Test
    void publicRegistrationStillRequiresCsrfToken() throws Exception {
        LoginInterceptor interceptor = new LoginInterceptor();
        MockHttpSession session = new MockHttpSession();

        MockHttpServletRequest page = new MockHttpServletRequest("GET", "/register");
        page.setServletPath("/register");
        page.setSession(session);
        assertTrue(interceptor.preHandle(page, new MockHttpServletResponse(), new Object()));
        String token = (String) session.getAttribute("csrfToken");
        assertNotNull(token);

        MockHttpServletRequest missing = new MockHttpServletRequest("POST", "/register");
        missing.setServletPath("/register");
        missing.setSession(session);
        MockHttpServletResponse rejected = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(missing, rejected, new Object()));
        assertEquals(403, rejected.getStatus());

        MockHttpServletRequest valid = new MockHttpServletRequest("POST", "/register");
        valid.setServletPath("/register");
        valid.setSession(session);
        valid.addParameter("_csrf", token);
        assertTrue(interceptor.preHandle(valid, new MockHttpServletResponse(), new Object()));
    }
}
