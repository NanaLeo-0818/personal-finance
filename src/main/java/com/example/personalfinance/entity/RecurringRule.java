package com.example.personalfinance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RecurringRule {
    private Long id;
    private Long userId;
    private Long categoryId;
    private String categoryName;
    private String type;
    private BigDecimal amount;
    private Integer dayOfMonth;
    private LocalDate startMonth;
    private LocalDate lastGeneratedMonth;
    private String remark;
    private Boolean active;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Integer getDayOfMonth() { return dayOfMonth; }
    public void setDayOfMonth(Integer dayOfMonth) { this.dayOfMonth = dayOfMonth; }
    public LocalDate getStartMonth() { return startMonth; }
    public void setStartMonth(LocalDate startMonth) { this.startMonth = startMonth; }
    public LocalDate getLastGeneratedMonth() { return lastGeneratedMonth; }
    public void setLastGeneratedMonth(LocalDate lastGeneratedMonth) { this.lastGeneratedMonth = lastGeneratedMonth; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
}
