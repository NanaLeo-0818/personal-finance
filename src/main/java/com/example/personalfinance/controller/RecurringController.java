package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.service.CategoryService;
import com.example.personalfinance.service.RecurringService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.YearMonth;

@Controller
public class RecurringController {
    private final RecurringService recurringService;
    private final CategoryService categoryService;

    public RecurringController(RecurringService recurringService, CategoryService categoryService) {
        this.recurringService = recurringService;
        this.categoryService = categoryService;
    }

    @GetMapping("/recurring")
    public String page(HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        recurringService.generateDue(userId, LocalDate.now());
        model.addAttribute("rules", recurringService.list(userId));
        model.addAttribute("categories", categoryService.list(userId));
        model.addAttribute("currentMonth", YearMonth.now().toString());
        return "recurring";
    }

    @PostMapping("/recurring")
    public String create(@RequestParam(name = "categoryId", required = false) Long categoryId,
                         @RequestParam(name = "type", defaultValue = "") String type,
                         @RequestParam(name = "amount", defaultValue = "") String amount,
                         @RequestParam(name = "dayOfMonth", required = false) Integer dayOfMonth,
                         @RequestParam(name = "startMonth", defaultValue = "") String startMonth,
                         @RequestParam(name = "remark", defaultValue = "") String remark,
                         HttpSession session, RedirectAttributes flash) {
        try {
            recurringService.create(SessionUser.requireId(session), categoryId, type,
                    amount, dayOfMonth, startMonth, remark);
            flash.addFlashAttribute("success", "固定收支已保存");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/recurring";
    }

    @PostMapping("/recurring/{id}/toggle")
    public String toggle(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        try {
            recurringService.toggle(SessionUser.requireId(session), id);
            flash.addFlashAttribute("success", "固定收支状态已更新");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/recurring";
    }

    @PostMapping("/recurring/{id}/delete")
    public String delete(@PathVariable Long id, HttpSession session, RedirectAttributes flash) {
        try {
            recurringService.delete(SessionUser.requireId(session), id);
            flash.addFlashAttribute("success", "固定收支已删除，历史账单保留");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/recurring";
    }
}
