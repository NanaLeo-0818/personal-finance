package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.service.CategoryService;
import com.example.personalfinance.service.ImportService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * 账单导入页面（C 负责的增量功能）
 *
 * POST 表单已带 _csrf，由 LoginInterceptor 统一校验；
 * 当前用户由 SessionUser.requireId 从 Session 的 userId(Long) 读取。
 */
@Controller
public class ImportController {
    private final ImportService importService;
    private final CategoryService categoryService;

    public ImportController(ImportService importService, CategoryService categoryService) {
        this.importService = importService;
        this.categoryService = categoryService;
    }

    @GetMapping("/records/import")
    public String page(HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        model.addAttribute("categories", categoryService.list(userId));
        return "import";
    }

    @PostMapping("/records/import")
    public String upload(@RequestParam(name = "csv", defaultValue = "") String csv,
                         HttpSession session, Model model, RedirectAttributes flash) {
        Long userId = SessionUser.requireId(session);
        try {
            ImportService.ImportResult result = importService.importCsv(userId, csv);
            flash.addFlashAttribute("success", "成功导入 " + result.success() + " 笔账单" +
                    (result.hasErrors() ? "，另有 " + result.errors().size() + " 行未导入" : ""));
            if (result.hasErrors()) {
                flash.addFlashAttribute("importErrors", result.errors());
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("categories", categoryService.list(userId));
            model.addAttribute("csv", csv);
            return "import";
        }
        return "redirect:/records/import";
    }
}
