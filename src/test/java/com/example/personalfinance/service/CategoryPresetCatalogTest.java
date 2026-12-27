package com.example.personalfinance.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class CategoryPresetCatalogTest {

    @Test
    void catalogHasExpectedUniqueSelections() {
        CategoryPresetCatalog catalog = new CategoryPresetCatalog();
        assertEquals(15, catalog.getGroups().size());
        assertEquals(125, catalog.size());
        assertEquals(20, catalog.getGroups().stream()
                .filter(group -> "INCOME".equals(group.getType()))
                .mapToInt(group -> group.getItems().size()).sum());
        assertEquals(15, catalog.getGroups().stream()
                .flatMap(group -> group.getItems().stream())
                .filter(CategoryPresetCatalog.Preset::isRecommended).count());
        assertNotNull(catalog.findById("EXPENSE|餐饮"));
    }
}
