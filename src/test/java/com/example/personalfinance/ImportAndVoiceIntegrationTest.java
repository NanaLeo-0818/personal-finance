package com.example.personalfinance;

import com.example.personalfinance.entity.Category;
import com.example.personalfinance.mapper.CategoryMapper;
import com.example.personalfinance.service.FinanceRecordService;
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class ImportAndVoiceIntegrationTest {
    @Autowired WebApplicationContext context;
    @Autowired CategoryMapper categoryMapper;
    @Autowired FinanceRecordService recordService;
    @Autowired UserService userService;

    @Test
    void voiceFormAndCsvImportRespectUserAndValidation() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).build();
        MockHttpSession session = new MockHttpSession();
        mvc.perform(get("/register").session(session)).andExpect(status().isOk());
        String token = (String) session.getAttribute("csrfToken");
        mvc.perform(post("/register").session(session).param("_csrf", token)
                .param("username", "importuser01").param("password", "password123")
                .param("confirmPassword", "password123")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/login").session(session).param("_csrf", token)
                .param("username", "importuser01").param("password", "password123"))
                .andExpect(status().is3xxRedirection());
        Long userId = (Long) session.getAttribute("userId");
        token = (String) session.getAttribute("csrfToken");

        // 语音记账页能打开，且带语音区与 _csrf
        String form = mvc.perform(get("/records/new").session(session))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertTrue(form.contains("语音记账"));
        assertTrue(form.contains("_csrf"));

        // 建两个分类
        mvc.perform(post("/categories").session(session).param("_csrf", token)
                .param("name", "餐饮").param("type", "EXPENSE")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/categories").session(session).param("_csrf", token)
                .param("name", "工资").param("type", "INCOME")).andExpect(status().is3xxRedirection());
        List<Category> categories = categoryMapper.findByUserId(userId);
        assertEquals(2, categories.size());

        // 导入页能打开
        mvc.perform(get("/records/import").session(session)).andExpect(status().isOk());

        // 导入 4 行：2 行合法、2 行有问题（分类不存在 / 金额非法）
        String csv = "日期,类型,分类,金额,备注\r\n"
                + LocalDate.now() + ",支出,餐饮,35.00,午饭\r\n"
                + LocalDate.now() + ",收入,工资,8000.00,本月工资\r\n"
                + LocalDate.now() + ",支出,不存在的分类,10.00,跳过\r\n"
                + LocalDate.now() + ",支出,餐饮,-5,跳过\r\n";
        mvc.perform(post("/records/import").session(session).param("_csrf", token)
                .param("csv", csv)).andExpect(status().is3xxRedirection());

        var month = YearMonth.now();
        assertEquals(2, recordService.listMonth(userId, month).size());
        assertEquals("8035.00", recordService.listMonth(userId, month).stream()
                .map(r -> r.getAmount()).reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add).toPlainString());

        // 没有 _csrf 的 POST 应被拦截（403）
        mvc.perform(post("/records/import").session(session)
                .param("csv", csv)).andExpect(status().isForbidden());

        // 第二个用户看不到导入的数据
        userService.register("importuser02", "password123", "password123");
        MockHttpSession other = new MockHttpSession();
        mvc.perform(get("/login").session(other)).andExpect(status().isOk());
        mvc.perform(post("/login").session(other)
                .param("_csrf", (String) other.getAttribute("csrfToken"))
                .param("username", "importuser02").param("password", "password123"))
                .andExpect(status().is3xxRedirection());
        assertTrue(recordService.listMonth((Long) other.getAttribute("userId"), month).isEmpty());
    }
}
