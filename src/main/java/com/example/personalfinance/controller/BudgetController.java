package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.config.MonthSelection;
import com.example.personalfinance.service.BudgetService;
import com.example.personalfinance.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.YearMonth;

@Controller
public class BudgetController {
    private final BudgetService budgetService;
    private final CategoryService categoryService;

    public BudgetController(BudgetService budgetService, CategoryService categoryService) {
        this.budgetService = budgetService;
        this.categoryService = categoryService;
    }

    @GetMapping("/budgets")
    public String page(@RequestParam(name = "month", required = false) String month,
                       HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        YearMonth selected = MonthSelection.parse(month);
        model.addAttribute("month", selected.toString());
        model.addAttribute("budgets", budgetService.listProgress(userId, selected));
        model.addAttribute("categories", categoryService.list(userId).stream()
                .filter(category -> "EXPENSE".equals(category.getType())).toList());
        return "budgets";
    }

    @PostMapping("/budgets")
    public String save(@RequestParam(name = "categoryId", required = false) Long categoryId,
                       @RequestParam(name = "month", defaultValue = "") String month,
                       @RequestParam(name = "amount", defaultValue = "") String amount,
                       HttpSession session, RedirectAttributes flash) {
        try {
            budgetService.save(SessionUser.requireId(session), categoryId, month, amount);
            flash.addFlashAttribute("success", "预算已保存");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/budgets?month=" + MonthSelection.parse(month);
    }

    @PostMapping("/budgets/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(name = "month", required = false) String month,
                         HttpSession session, RedirectAttributes flash) {
        try {
            budgetService.delete(SessionUser.requireId(session), id);
            flash.addFlashAttribute("success", "预算已删除");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/budgets?month=" + MonthSelection.parse(month);
    }
}
