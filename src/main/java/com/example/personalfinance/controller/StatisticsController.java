package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.config.MonthSelection;
import com.example.personalfinance.service.BudgetService;
import com.example.personalfinance.service.RecurringService;
import com.example.personalfinance.service.StatisticsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.YearMonth;

@Controller
public class StatisticsController {
    private final StatisticsService statisticsService;
    private final BudgetService budgetService;
    private final RecurringService recurringService;

    public StatisticsController(StatisticsService statisticsService, BudgetService budgetService,
                                RecurringService recurringService) {
        this.statisticsService = statisticsService;
        this.budgetService = budgetService;
        this.recurringService = recurringService;
    }

    @GetMapping("/statistics")
    public String page(@RequestParam(name = "month", required = false) String rawMonth,
                       HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        recurringService.generateDue(userId, LocalDate.now());
        YearMonth month = MonthSelection.parse(rawMonth);
        StatisticsService.Dashboard dashboard = statisticsService.dashboard(userId, month);
        model.addAttribute("month", month.toString());
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("budgets", budgetService.listProgress(userId, month));
        model.addAttribute("days", dashboard.days());
        model.addAttribute("dailyIncome", dashboard.dailyIncome());
        model.addAttribute("dailyExpense", dashboard.dailyExpense());
        model.addAttribute("rankingNames", dashboard.ranking().stream()
                .map(StatisticsService.CategoryTotal::name).toList());
        model.addAttribute("rankingAmounts", dashboard.ranking().stream()
                .map(StatisticsService.CategoryTotal::amount).toList());
        return "statistics";
    }
}
