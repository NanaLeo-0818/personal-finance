package com.example.personalfinance.controller;

import com.example.personalfinance.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class UserControllerTest {

    @Test
    void successfulRegistrationGoesToLogin() {
        UserController controller = new UserController(mock(UserService.class));
        RedirectAttributesModelMap flash = new RedirectAttributesModelMap();

        String view = controller.register("student01", "password123", "password123",
                new ExtendedModelMap(), flash);

        assertEquals("redirect:/login", view);
        assertEquals("注册成功，请登录。", flash.getFlashAttributes().get("success"));
    }
}
