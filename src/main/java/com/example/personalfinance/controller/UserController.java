package com.example.personalfinance.controller;

import com.example.personalfinance.service.UserService;
import com.example.personalfinance.config.SessionUser;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.example.personalfinance.entity.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.UUID;

@Controller
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

    @PostMapping("/register")
    public String register(
            @RequestParam(name = "username", defaultValue = "")
            String username,
            @RequestParam(name = "password", defaultValue = "")
            String password,
            @RequestParam(name = "confirmPassword", defaultValue = "")
            String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            userService.register(username, password, confirmPassword);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            return "register";
        }

        redirectAttributes.addFlashAttribute(
                "success", "注册成功，请登录。");

        return "redirect:/login";
    }
    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        if (session.getAttribute("userId") instanceof Long) {
            return "redirect:/";
        }
        return "login";
    }

    @PostMapping("/login")
    public String login(
            @RequestParam(name = "username", defaultValue = "")
            String username,
            @RequestParam(name = "password", defaultValue = "")
            String password,
            HttpServletRequest request,
            Model model) {

        User user;

        try {
            user = userService.login(username, password);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("username", username);
            return "login";
        }

        HttpSession session = request.getSession();
        request.changeSessionId();

        session.setAttribute("userId", user.getId());
        session.setAttribute("username", user.getUsername());
        session.setAttribute("csrfToken", UUID.randomUUID().toString());

        return "redirect:/";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        return "redirect:/login";
    }

    @GetMapping("/account/password")
    public String passwordPage() {
        return "password";
    }

    @PostMapping("/account/password")
    public String changePassword(
            @RequestParam(name = "oldPassword", defaultValue = "") String oldPassword,
            @RequestParam(name = "newPassword", defaultValue = "") String newPassword,
            @RequestParam(name = "confirmPassword", defaultValue = "") String confirmPassword,
            HttpSession session, Model model, RedirectAttributes redirectAttributes) {
        try {
            userService.changePassword(SessionUser.requireId(session), oldPassword,
                    newPassword, confirmPassword);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "password";
        }
        redirectAttributes.addFlashAttribute("success", "密码修改成功");
        return "redirect:/account/password";
    }
}
