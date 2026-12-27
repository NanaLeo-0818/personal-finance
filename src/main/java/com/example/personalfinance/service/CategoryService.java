package com.example.personalfinance.service;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.mapper.CategoryMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

@Service
public class CategoryService {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(CategoryService.class);
    private static final int MAX_PRESET_SELECTIONS = 200;

    private final CategoryMapper categoryMapper;
    private final CategoryPresetCatalog presetCatalog;

    public CategoryService(CategoryMapper categoryMapper,
                           CategoryPresetCatalog presetCatalog) {
        this.categoryMapper = categoryMapper;
        this.presetCatalog = presetCatalog;
    }

    public List<Category> list(Long userId) {
        requirePositiveId(userId, "请先登录");
        return categoryMapper.findByUserId(userId);
    }

    public void create(Long userId, String name, String type) {
        requirePositiveId(userId, "请先登录");
        name = normalizeName(name);
        requireType(type);

        try {
            if (categoryMapper.insert(newCategory(userId, name, type)) != 1) {
                throw new IllegalStateException("分类未能保存，请重试");
            }
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("同一类型下已存在这个分类名称");
        }
    }

    @Transactional
    public BulkAddResult addPresets(Long userId, List<String> presetIds) {
        requirePositiveId(userId, "请先登录");

        if (presetIds == null || presetIds.isEmpty()) {
            throw new IllegalArgumentException("请先勾选需要添加的常用分类");
        }
        if (presetIds.size() > MAX_PRESET_SELECTIONS) {
            throw new IllegalArgumentException("一次最多选择200个分类，请减少选择后重试");
        }

        List<Category> categories = new ArrayList<>();

        for (String presetId : new LinkedHashSet<>(presetIds)) {
            if (presetId == null || presetId.length() > 128) {
                throw new IllegalArgumentException("分类选项无效，请刷新页面后重新选择");
            }

            CategoryPresetCatalog.Preset preset =
                    presetCatalog.findById(presetId);

            if (preset == null) {
                throw new IllegalArgumentException("分类选项无效，请刷新页面后重新选择");
            }

            String name = normalizeName(preset.getName());
            requireType(preset.getType());
            categories.add(newCategory(userId, name, preset.getType()));
        }

        int added = 0;
        int skipped = 0;

        for (Category category : categories) {
            try {
                if (categoryMapper.insert(category) != 1) {
                    throw new IllegalStateException("分类未能保存，请重试");
                }
                added++;
            } catch (DuplicateKeyException e) {
                skipped++;
            }
        }

        return new BulkAddResult(added, skipped);
    }

    @Transactional
    public void rename(Long userId, Long id, String name) {
        requirePositiveId(userId, "请先登录");
        requirePositiveId(id, "分类不存在或无权操作");
        name = normalizeName(name);

        Category category = findOwned(id, userId);
        if (name.equals(category.getName())) {
            return;
        }

        try {
            int updated = categoryMapper.updateName(id, userId, name);

            if (updated == 0) {
                Category current = categoryMapper.findByIdAndUserId(id, userId);

                if (current == null) {
                    throw new IllegalArgumentException("分类不存在或无权操作");
                }
                if (!name.equals(current.getName())) {
                    throw new IllegalStateException("分类名称未能保存，请刷新后重试");
                }
            }
        } catch (DuplicateKeyException e) {
            throw new IllegalArgumentException("同一类型下已存在这个分类名称");
        }
    }

    @Transactional
    public void delete(Long userId, Long id) {
        requirePositiveId(userId, "请先登录");
        requirePositiveId(id, "分类不存在或无权操作");
        findOwned(id, userId);

        if (categoryMapper.recordsTableExists() > 0
                && categoryMapper.hasRestrictRecordForeignKey() == 0) {
            LOGGER.warn("Blocked category deletion: records.category_id requires "
                    + "a RESTRICT/NO ACTION foreign key to categories.id; "
                    + "userId={}, categoryId={}", userId, id);
            throw new IllegalArgumentException(
                    "分类暂时无法删除，请联系管理员检查账单关联设置。");
        }

        try {
            if (categoryMapper.deleteByIdAndUserId(id, userId) == 0) {
                throw new IllegalArgumentException("分类不存在或无权操作");
            }
        } catch (DataIntegrityViolationException e) {
            if (isReferencedCategory(e)) {
                throw new IllegalArgumentException("该分类已被账单、预算或固定收支使用，暂时不能删除。");
            }
            throw e;
        }
    }

    private Category findOwned(Long id, Long userId) {
        Category category = categoryMapper.findByIdAndUserId(id, userId);
        if (category == null) {
            throw new IllegalArgumentException("分类不存在或无权操作");
        }
        return category;
    }

    private static String normalizeName(String name) {
        String normalized = name == null ? "" : name.strip();
        if (normalized.isBlank() || normalized.length() > 50) {
            throw new IllegalArgumentException("分类名称需要1～50个字符");
        }
        return normalized;
    }

    private static void requireType(String type) {
        if (!"INCOME".equals(type) && !"EXPENSE".equals(type)) {
            throw new IllegalArgumentException("分类类型不正确");
        }
    }

    private static void requirePositiveId(Long id, String message) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(message);
        }
    }

    private static Category newCategory(Long userId, String name, String type) {
        Category category = new Category();
        category.setUserId(userId);
        category.setName(name);
        category.setType(type);
        return category;
    }

    private static boolean isReferencedCategory(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sqlException) {
                for (SQLException sql = sqlException;
                     sql != null; sql = sql.getNextException()) {
                    if (sql.getErrorCode() == 1451) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public record BulkAddResult(int added, int skipped) {
    }
}
