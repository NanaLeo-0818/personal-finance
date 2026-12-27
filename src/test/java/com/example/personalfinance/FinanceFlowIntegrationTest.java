package com.example.personalfinance;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.service.FinanceRecordService;
import com.example.personalfinance.service.BudgetService;
import com.example.personalfinance.service.StatisticsService;
import com.example.personalfinance.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class FinanceFlowIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired CategoryMapper categoryMapper;
    @Autowired FinanceRecordService recordService;
    @Autowired BudgetService budgetService;
    @Autowired StatisticsService statisticsService;
    @Autowired UserService userService;

    @Test
    void registrationRecordsBudgetRecurringStatisticsAndIsolationWork() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/register").session(session)).andExpect(status().isOk());
        String token = (String) session.getAttribute("csrfToken");
        assertNotNull(token);

        mvc.perform(post("/register").session(session).param("_csrf", token)
                .param("username", "flowuser01").param("password", "password123")
                .param("confirmPassword", "password123")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").session(session).param("_csrf", token)
                .param("username", "flowuser01").param("password", "password123"))
                .andExpect(status().is3xxRedirection());
        Long userId = (Long) session.getAttribute("userId");
        assertNotNull(userId);
        token = (String) session.getAttribute("csrfToken");

        String emptyHome = mvc.perform(get("/").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(emptyHome.contains("本月已记录"));
        assertTrue(emptyHome.contains("还没有趋势数据"));

        mvc.perform(get("/categories").session(session)).andExpect(status().isOk());
        mvc.perform(post("/categories").session(session).param("_csrf", token)
                .param("name", "测试餐饮").param("type", "EXPENSE"))
                .andExpect(status().is3xxRedirection());
        List<Category> categories = categoryMapper.findByUserId(userId);
        assertEquals(1, categories.size());
        String categoryId = categories.get(0).getId().toString();

        mvc.perform(get("/records/new").session(session)).andExpect(status().isOk());
        mvc.perform(post("/records").session(session).param("_csrf", token)
                .param("categoryId", categoryId).param("type", "EXPENSE")
                .param("amount", "50.20").param("recordDate", LocalDate.now().toString())
                .param("remark", "=1+1"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/records").session(session)).andExpect(status().isOk());
        mvc.perform(get("/records").session(session).param("type", "EXPENSE")
                .param("categoryId", categoryId)).andExpect(status().isOk());
        String csv = mvc.perform(get("/records/export").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(csv.contains("'=1+1"));

        mvc.perform(post("/budgets").session(session).param("_csrf", token)
                .param("categoryId", categoryId).param("month", YearMonth.now().toString())
                .param("amount", "60.00")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/budgets").session(session)).andExpect(status().isOk());

        mvc.perform(post("/recurring").session(session).param("_csrf", token)
                .param("categoryId", categoryId).param("type", "EXPENSE")
                .param("amount", "12.00").param("dayOfMonth", "1")
                .param("startMonth", YearMonth.now().toString()).param("remark", "固定支出"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(get("/recurring").session(session)).andExpect(status().isOk());
        mvc.perform(get("/statistics").session(session)).andExpect(status().isOk());
        mvc.perform(get("/recurring").session(session)).andExpect(status().isOk());
        assertEquals(2, recordService.listMonth(userId, YearMonth.now()).size());
        assertEquals("已超支", budgetService.listProgress(userId, YearMonth.now()).get(0).getStatus());
        assertEquals("62.20", statisticsService.dashboard(userId, YearMonth.now())
                .expense().toPlainString());
        String activeHome = mvc.perform(get("/").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(activeHome.contains("home-trend"));
        assertTrue(activeHome.contains("62.20"));
        mvc.perform(get("/statistics").session(session).param("month", "bad-month"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/account/password").session(session)).andExpect(status().isOk());
        mvc.perform(post("/account/password").session(session).param("_csrf", token)
                .param("oldPassword", "password123").param("newPassword", "newpassword456")
                .param("confirmPassword", "newpassword456"))
                .andExpect(status().is3xxRedirection());
        assertThrows(IllegalArgumentException.class,
                () -> userService.login("flowuser01", "password123"));
        assertNotNull(userService.login("flowuser01", "newpassword456"));

        Long manualId = recordService.listMonth(userId, YearMonth.now()).stream()
                .filter(record -> "MANUAL".equals(record.getSource()))
                .findFirst().orElseThrow().getId();
        mvc.perform(get("/records/{id}/edit", manualId).session(session))
                .andExpect(status().isOk());
        mvc.perform(post("/records/{id}/edit", manualId).session(session)
                .param("_csrf", token).param("categoryId", categoryId)
                .param("type", "EXPENSE").param("amount", "55.20")
                .param("recordDate", LocalDate.now().toString()).param("remark", "已修改"))
                .andExpect(status().is3xxRedirection());
        assertEquals("55.20", recordService.findOwned(userId, manualId).getAmount().toPlainString());
        mvc.perform(post("/records/{id}/delete", manualId).session(session)
                .param("_csrf", token).param("month", YearMonth.now().toString()))
                .andExpect(status().is3xxRedirection());
        assertEquals(1, recordService.listMonth(userId, YearMonth.now()).size());

        userService.register("flowuser02", "password123", "password123");
        MockHttpSession other = new MockHttpSession();
        mvc.perform(get("/login").session(other)).andExpect(status().isOk());
        mvc.perform(post("/login").session(other)
                .param("_csrf", (String) other.getAttribute("csrfToken"))
                .param("username", "flowuser02").param("password", "password123"))
                .andExpect(status().is3xxRedirection());
        assertTrue(recordService.listMonth((Long) other.getAttribute("userId"),
                YearMonth.now()).isEmpty());
        String otherHome = mvc.perform(get("/").session(other))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(otherHome.contains("还没有趋势数据"));
        assertTrue(!otherHome.contains("测试餐饮"));
        Long firstRecordId = recordService.listMonth(userId, YearMonth.now()).get(0).getId();
        mvc.perform(get("/records/{id}/edit", firstRecordId).session(other))
                .andExpect(status().isNotFound());
        assertThrows(IllegalArgumentException.class,
                () -> recordService.create((Long) other.getAttribute("userId"),
                        categories.get(0).getId(), "EXPENSE", "1.00",
                        LocalDate.now().toString(), ""));
    }
}
