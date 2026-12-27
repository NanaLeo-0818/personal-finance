package com.example.personalfinance.controller;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.service.CategoryPresetCatalog;
import com.example.personalfinance.service.CategoryService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Controller
public class CategoryController {

    private final CategoryService categoryService;
    private final CategoryPresetCatalog presetCatalog;

    public CategoryController(CategoryService categoryService,
                              CategoryPresetCatalog presetCatalog) {
        this.categoryService = categoryService;
        this.presetCatalog = presetCatalog;
    }

    @GetMapping("/categories")
    public String categories(HttpSession session, Model model) {
        return render(currentUserId(session), model);
    }

    @PostMapping("/categories")
    public String create(
            @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "type", defaultValue = "") String type,
            HttpSession session,
            Model model,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserId(session);

        try {
            categoryService.create(userId, name, type);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("inputName", name);
            model.addAttribute("inputType", type);
            return render(userId, model);
        }

        redirectAttributes.addFlashAttribute("success", "分类添加成功");
        return "redirect:/categories";
    }

    @PostMapping("/categories/presets")
    public String addPresets(
            @RequestParam(name = "presetIds", required = false)
            List<String> presetIds,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserId(session);

        try {
            CategoryService.BulkAddResult result =
                    categoryService.addPresets(userId, presetIds);

            redirectAttributes.addFlashAttribute("success",
                    "新增 " + result.added() + " 项分类，已存在的 "
                            + result.skipped() + " 项已跳过。");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/rename")
    public String rename(
            @PathVariable(name = "id") Long id,
            @RequestParam(name = "name", defaultValue = "") String name,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserId(session);

        try {
            categoryService.rename(userId, id, name);
            redirectAttributes.addFlashAttribute("success", "分类名称已保存");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/categories";
    }

    @PostMapping("/categories/{id}/delete")
    public String delete(
            @PathVariable(name = "id") Long id,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Long userId = currentUserId(session);

        try {
            categoryService.delete(userId, id);
            redirectAttributes.addFlashAttribute("success", "分类已删除");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }

        return "redirect:/categories";
    }

    private String render(Long userId, Model model) {
        List<Category> categories = categoryService.list(userId);
        Set<String> existingPresetIds = new HashSet<>();

        for (Category category : categories) {
            existingPresetIds.add(CategoryPresetCatalog.idFor(
                    category.getType(), category.getName()));
        }

        model.addAttribute("categories", categories);
        model.addAttribute("presetGroups", presetCatalog.getGroups());
        model.addAttribute("presetCount", presetCatalog.size());
        model.addAttribute("existingPresetIds", existingPresetIds);

        return "categories";
    }

    private static Long currentUserId(HttpSession session) {
        Object value = session.getAttribute("userId");

        if (value instanceof Long userId && userId > 0) {
            return userId;
        }

        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先登录");
    }
}