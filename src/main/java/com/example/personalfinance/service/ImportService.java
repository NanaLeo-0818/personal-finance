package com.example.personalfinance.service;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.entity.FinanceRecord;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.mapper.FinanceRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 账单 CSV 导入（C 负责的增量功能）
 *
 * 约定：
 * - 列顺序：日期,类型,分类,金额,备注（来源列可选，忽略）
 * - 类型支持「收入 / 支出」或「INCOME / EXPENSE」
 * - 分类按「当前用户的分类名 + 类型」匹配，不自动新建分类，避免越权与脏数据
 * - 所有字段复用 FinanceInput 校验；source 统一写为 MANUAL（不改 records.source 的 CHECK 约束）
 * - 逐行处理：合法行入库，问题行记录原因并跳过，不中断整批导入
 */
@Service
public class ImportService {
    private static final int MAX_ROWS = 1000;

    private final FinanceRecordMapper recordMapper;
    private final CategoryMapper categoryMapper;

    public ImportService(FinanceRecordMapper recordMapper, CategoryMapper categoryMapper) {
        this.recordMapper = recordMapper;
        this.categoryMapper = categoryMapper;
    }

    @Transactional
    public ImportResult importCsv(Long userId, String csv) {
        FinanceInput.id(userId);
        if (csv == null || csv.isBlank()) {
            throw new IllegalArgumentException("请先选择文件或粘贴 CSV 内容");
        }
        String content = csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
        List<List<String>> rows = parseCsv(content);
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("CSV 内容为空");
        }

        // 建立当前用户「类型 + 分类名」-> 分类ID 的索引
        Map<String, Long> categoryIndex = new HashMap<>();
        for (Category category : categoryMapper.findByUserId(userId)) {
            categoryIndex.put(category.getType() + "\u0000" + category.getName(), category.getId());
        }

        int success = 0;
        List<String> errors = new ArrayList<>();
        int dataRows = 0;
        for (int i = 0; i < rows.size(); i++) {
            List<String> cells = rows.get(i);
            int lineNo = i + 1;
            if (isBlankRow(cells) || isHeader(cells)) continue;
            dataRows++;
            if (dataRows > MAX_ROWS) {
                errors.add("第 " + lineNo + " 行：一次最多导入 " + MAX_ROWS + " 条，超出部分已忽略");
                break;
            }
            try {
                String rawType = cell(cells, 1);
                String type = normalizeType(rawType);
                FinanceInput.type(type);
                String categoryName = cell(cells, 2).trim();
                Long categoryId = categoryIndex.get(type + "\u0000" + categoryName);
                if (categoryId == null) {
                    throw new IllegalArgumentException("分类「" + categoryName + "」不存在或与类型不匹配，请先到分类管理添加");
                }
                FinanceRecord record = new FinanceRecord();
                record.setUserId(userId);
                record.setCategoryId(categoryId);
                record.setType(type);
                record.setAmount(FinanceInput.amount(cell(cells, 3)));
                record.setRecordDate(FinanceInput.date(cell(cells, 0)));
                record.setRemark(FinanceInput.remark(unescapeRemark(cell(cells, 4))));
                record.setSource("MANUAL");
                if (recordMapper.insert(record) != 1) {
                    throw new IllegalStateException("保存失败");
                }
                success++;
            } catch (IllegalArgumentException e) {
                errors.add("第 " + lineNo + " 行：" + e.getMessage());
            }
        }
        if (dataRows == 0) {
            throw new IllegalArgumentException("没有可导入的数据行，请按「日期,类型,分类,金额,备注」格式填写");
        }
        return new ImportResult(success, errors);
    }

    private static String normalizeType(String raw) {
        String value = raw == null ? "" : raw.trim();
        if ("收入".equals(value) || "INCOME".equalsIgnoreCase(value)) return "INCOME";
        if ("支出".equals(value) || "EXPENSE".equalsIgnoreCase(value)) return "EXPENSE";
        return value; // 交给 FinanceInput.type 统一报错
    }

    /** 还原导出时防表格公式注入所加的前导单引号 */
    private static String unescapeRemark(String raw) {
        String value = raw == null ? "" : raw;
        if (value.length() > 1 && value.charAt(0) == '\''
                && "=+-@\t\r\n".indexOf(value.charAt(1)) >= 0) {
            return value.substring(1);
        }
        return value;
    }

    private static boolean isHeader(List<String> cells) {
        return cells.size() >= 2 && "日期".equals(cell(cells, 0).trim()) && "类型".equals(cell(cells, 1).trim());
    }

    private static boolean isBlankRow(List<String> cells) {
        for (String c : cells) {
            if (c != null && !c.isBlank()) return false;
        }
        return true;
    }

    private static String cell(List<String> cells, int index) {
        return index < cells.size() ? cells.get(index) : "";
    }

    /** 支持引号字段、双引号转义、引号内逗号与换行的 CSV 解析 */
    private static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(ch);
                }
            } else {
                if (ch == '"' && field.length() == 0) {
                    inQuotes = true;
                } else if (ch == ',') {
                    row.add(field.toString());
                    field.setLength(0);
                } else if (ch == '\r' || ch == '\n') {
                    if (ch == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                    row.add(field.toString());
                    field.setLength(0);
                    rows.add(row);
                    row = new ArrayList<>();
                } else {
                    field.append(ch);
                }
            }
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }

    public record ImportResult(int success, List<String> errors) {
        public boolean hasErrors() { return !errors.isEmpty(); }
    }
}
