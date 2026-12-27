package com.example.personalfinance.controller;

import com.example.personalfinance.config.SessionUser;
import com.example.personalfinance.config.MonthSelection;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.service.CategoryService;
import com.example.personalfinance.service.FinanceRecordService;
import com.example.personalfinance.service.RecurringService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Controller
public class FinanceRecordController {
    private final FinanceRecordService recordService;
    private final CategoryService categoryService;
    private final RecurringService recurringService;

    public FinanceRecordController(FinanceRecordService recordService,
                                   CategoryService categoryService,
                                   RecurringService recurringService) {
        this.recordService = recordService;
        this.categoryService = categoryService;
        this.recurringService = recurringService;
    }

    @GetMapping("/records")
    public String list(@RequestParam(name = "month", required = false) String rawMonth,
                       @RequestParam(name = "type", required = false) String type,
                       @RequestParam(name = "categoryId", required = false) Long categoryId,
                       HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        recurringService.generateDue(userId, LocalDate.now());
        YearMonth month = MonthSelection.parse(rawMonth);
        model.addAttribute("month", month.toString());
        model.addAttribute("type", type == null ? "" : type);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("categories", categoryService.list(userId));
        try {
            model.addAttribute("records", recordService.list(userId, month, type, categoryId));
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("records", List.of());
        }
        return "records";
    }

    @GetMapping("/records/new")
    public String newForm(HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        return form(model, userId, null, "EXPENSE", "", LocalDate.now().toString(), "", null);
    }

    @GetMapping("/records/{id}/edit")
    public String editForm(@PathVariable Long id, HttpSession session, Model model) {
        Long userId = SessionUser.requireId(session);
        FinanceRecord record;
        try {
            record = recordService.findOwned(userId, id);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "账单不存在");
        }
        return form(model, userId, id, record.getType(), record.getAmount().toPlainString(),
                record.getRecordDate().toString(), record.getRemark(), record.getCategoryId());
    }

    @PostMapping("/records")
    public String create(@RequestParam(name = "categoryId", required = false) Long categoryId,
                         @RequestParam(name = "type", defaultValue = "") String type,
                         @RequestParam(name = "amount", defaultValue = "") String amount,
                         @RequestParam(name = "recordDate", defaultValue = "") String date,
                         @RequestParam(name = "remark", defaultValue = "") String remark,
                         HttpSession session, Model model, RedirectAttributes flash) {
        Long userId = SessionUser.requireId(session);
        try {
            recordService.create(userId, categoryId, type, amount, date, remark);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return form(model, userId, null, type, amount, date, remark, categoryId);
        }
        flash.addFlashAttribute("success", "账单已保存");
        return "redirect:/records?month=" + YearMonth.from(LocalDate.parse(date));
    }

    @PostMapping("/records/{id}/edit")
    public String update(@PathVariable Long id,
                         @RequestParam(name = "categoryId", required = false) Long categoryId,
                         @RequestParam(name = "type", defaultValue = "") String type,
                         @RequestParam(name = "amount", defaultValue = "") String amount,
                         @RequestParam(name = "recordDate", defaultValue = "") String date,
                         @RequestParam(name = "remark", defaultValue = "") String remark,
                         HttpSession session, Model model, RedirectAttributes flash) {
        Long userId = SessionUser.requireId(session);
        try {
            recordService.update(userId, id, categoryId, type, amount, date, remark);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return form(model, userId, id, type, amount, date, remark, categoryId);
        }
        flash.addFlashAttribute("success", "账单已更新");
        return "redirect:/records?month=" + YearMonth.from(LocalDate.parse(date));
    }

    @PostMapping("/records/{id}/delete")
    public String delete(@PathVariable Long id,
                         @RequestParam(name = "month", required = false) String rawMonth,
                         HttpSession session, RedirectAttributes flash) {
        YearMonth month = MonthSelection.parse(rawMonth);
        try {
            recordService.delete(SessionUser.requireId(session), id);
            flash.addFlashAttribute("success", "账单已删除");
        } catch (IllegalArgumentException e) {
            flash.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/records?month=" + month;
    }

    @GetMapping("/records/export")
    public ResponseEntity<byte[]> export(@RequestParam(name = "month", required = false) String rawMonth,
                                         HttpSession session) {
        YearMonth month = MonthSelection.parse(rawMonth);
        Long userId = SessionUser.requireId(session);
        recurringService.generateDue(userId, LocalDate.now());
        List<FinanceRecord> records = recordService.listMonth(userId, month);
        StringBuilder csv = new StringBuilder("\uFEFF日期,类型,分类,金额,备注,来源\r\n");
        for (FinanceRecord record : records) {
            csv.append(record.getRecordDate()).append(',')
                    .append("INCOME".equals(record.getType()) ? "收入" : "支出").append(',')
                    .append(csvCell(record.getCategoryName())).append(',')
                    .append(record.getAmount().toPlainString()).append(',')
                    .append(csvCell(record.getRemark())).append(',')
                    .append("RECURRING".equals(record.getSource()) ? "固定收支" : "手动记录")
                    .append("\r\n");
        }
        byte[] bytes = csv.toString().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=records-" + month + ".csv")
                .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .body(bytes);
    }

    private String form(Model model, Long userId, Long editId, String type, String amount,
                        String date, String remark, Long categoryId) {
        model.addAttribute("categories", categoryService.list(userId));
        model.addAttribute("editId", editId);
        model.addAttribute("formAction", editId == null ? "/records" : "/records/" + editId + "/edit");
        model.addAttribute("inputType", type);
        model.addAttribute("inputAmount", amount);
        model.addAttribute("inputDate", date);
        model.addAttribute("inputRemark", remark);
        model.addAttribute("inputCategoryId", categoryId);
        return "record-form";
    }

    private static String csvCell(String raw) {
        String value = raw == null ? "" : raw;
        if (!value.isEmpty() && "=+-@\t\r\n".indexOf(value.charAt(0)) >= 0) value = "'" + value;
        return '"' + value.replace("\"", "\"\"") + '"';
    }
}
