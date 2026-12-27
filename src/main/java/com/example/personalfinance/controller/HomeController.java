package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.service.BudgetService;
import com.example.personalfinance.service.FinanceRecordService;
import com.example.personalfinance.service.RecurringService;
import com.example.personalfinance.service.StatisticsService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Controller
public class HomeController {

    private final FinanceRecordService recordService;
    private final StatisticsService statisticsService;
    private final BudgetService budgetService;
    private final RecurringService recurringService;

    public HomeController(FinanceRecordService recordService,
                          StatisticsService statisticsService,
                          BudgetService budgetService,
                          RecurringService recurringService) {
        this.recordService = recordService;
        this.statisticsService = statisticsService;
        this.budgetService = budgetService;
        this.recurringService = recurringService;
    }

    @GetMapping("/")
    public String index(HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        recurringService.generateDue(userId, today);

        StatisticsService.Dashboard dashboard = statisticsService.dashboard(userId, month);
        List<FinanceRecord> monthlyRecords = recordService.listMonth(userId, month);
        List<BudgetService.BudgetProgress> budgets = budgetService.listProgress(userId, month);

        model.addAttribute("today", today);
        model.addAttribute("month", month);
        model.addAttribute("todayLabel", today.format(DateTimeFormatter.ofPattern("yyyy年M月d日")));
        model.addAttribute("monthLabel", month.format(DateTimeFormatter.ofPattern("yyyy年M月")));
        model.addAttribute("dashboard", dashboard);
        model.addAttribute("recordCount", monthlyRecords.size());
        model.addAttribute("recentRecords", monthlyRecords.stream().limit(5).toList());
        model.addAttribute("budgetPreview", budgets.stream()
                .sorted((a, b) -> Integer.compare(b.getPercent(), a.getPercent()))
                .limit(3).toList());
        model.addAttribute("budgetAlertCount", budgets.stream()
                .filter(budget -> !"正常".equals(budget.getStatus())).count());
        model.addAttribute("rankingPreview", dashboard.ranking().stream().limit(5).toList());
        model.addAttribute("chartDays", dashboard.days());
        model.addAttribute("chartIncome", dashboard.dailyIncome());
        model.addAttribute("chartExpense", dashboard.dailyExpense());
        model.addAttribute("chartCategoryNames", dashboard.ranking().stream()
                .map(StatisticsService.CategoryTotal::name).toList());
        model.addAttribute("chartCategoryAmounts", dashboard.ranking().stream()
                .map(StatisticsService.CategoryTotal::amount).toList());
        return "index";
    }
}
