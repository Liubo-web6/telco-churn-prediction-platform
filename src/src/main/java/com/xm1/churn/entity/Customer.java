package com.xm1.churn.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 客户实体，对应表 customer。
 * 字段名与 P1 训练数据 19 列保持一致，@JsonProperty 保证返回给前端的 JSON 键名与 CSV 列名完全相同。
 */
@TableName("customer")
public class Customer {

    @TableId(value = "customerID", type = IdType.INPUT)
    @JsonProperty("customerID")
    private String customerID;

    @TableField("gender")
    @JsonProperty("gender")
    private String gender;

    @TableField("SeniorCitizen")
    @JsonProperty("SeniorCitizen")
    private Integer seniorCitizen;

    @TableField("Partner")
    @JsonProperty("Partner")
    private String partner;
    @TableField("Dependents")
    @JsonProperty("Dependents")
    private String dependents;
    @TableField("tenure")
    @JsonProperty("tenure")
    private Integer tenure;
    @TableField("PhoneService")
    @JsonProperty("PhoneService")
    private String phoneService;
    @TableField("MultipleLines")
    @JsonProperty("MultipleLines")
    private String multipleLines;
    @TableField("InternetService")
    @JsonProperty("InternetService")
    private String internetService;
    @TableField("OnlineSecurity")
    @JsonProperty("OnlineSecurity")
    private String onlineSecurity;
    @TableField("OnlineBackup")
    @JsonProperty("OnlineBackup")
    private String onlineBackup;
    @TableField("DeviceProtection")
    @JsonProperty("DeviceProtection")
    private String deviceProtection;
    @TableField("TechSupport")
    @JsonProperty("TechSupport")
    private String techSupport;
    @TableField("StreamingTV")
    @JsonProperty("StreamingTV")
    private String streamingTV;
    @TableField("StreamingMovies")
    @JsonProperty("StreamingMovies")
    private String streamingMovies;
    @TableField("Contract")
    @JsonProperty("Contract")
    private String contract;
    @TableField("PaperlessBilling")
    @JsonProperty("PaperlessBilling")
    private String paperlessBilling;
    @TableField("PaymentMethod")
    @JsonProperty("PaymentMethod")
    private String paymentMethod;

    @TableField("MonthlyCharges")
    @JsonProperty("MonthlyCharges")
    private BigDecimal monthlyCharges;

    @TableField("TotalCharges")
    @JsonProperty("TotalCharges")
    private BigDecimal totalCharges;

    /** 真实标签（仅复盘评估用，不参与预测） */
    @TableField("actual_churn")
    @JsonProperty("actual_churn")
    private Integer actualChurn;

    @TableField("created_at")
    @JsonProperty("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    public String getCustomerID() { return customerID; }
    public void setCustomerID(String customerID) { this.customerID = customerID; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public Integer getSeniorCitizen() { return seniorCitizen; }
    public void setSeniorCitizen(Integer seniorCitizen) { this.seniorCitizen = seniorCitizen; }
    public String getPartner() { return partner; }
    public void setPartner(String partner) { this.partner = partner; }
    public String getDependents() { return dependents; }
    public void setDependents(String dependents) { this.dependents = dependents; }
    public Integer getTenure() { return tenure; }
    public void setTenure(Integer tenure) { this.tenure = tenure; }
    public String getPhoneService() { return phoneService; }
    public void setPhoneService(String phoneService) { this.phoneService = phoneService; }
    public String getMultipleLines() { return multipleLines; }
    public void setMultipleLines(String multipleLines) { this.multipleLines = multipleLines; }
    public String getInternetService() { return internetService; }
    public void setInternetService(String internetService) { this.internetService = internetService; }
    public String getOnlineSecurity() { return onlineSecurity; }
    public void setOnlineSecurity(String onlineSecurity) { this.onlineSecurity = onlineSecurity; }
    public String getOnlineBackup() { return onlineBackup; }
    public void setOnlineBackup(String onlineBackup) { this.onlineBackup = onlineBackup; }
    public String getDeviceProtection() { return deviceProtection; }
    public void setDeviceProtection(String deviceProtection) { this.deviceProtection = deviceProtection; }
    public String getTechSupport() { return techSupport; }
    public void setTechSupport(String techSupport) { this.techSupport = techSupport; }
    public String getStreamingTV() { return streamingTV; }
    public void setStreamingTV(String streamingTV) { this.streamingTV = streamingTV; }
    public String getStreamingMovies() { return streamingMovies; }
    public void setStreamingMovies(String streamingMovies) { this.streamingMovies = streamingMovies; }
    public String getContract() { return contract; }
    public void setContract(String contract) { this.contract = contract; }
    public String getPaperlessBilling() { return paperlessBilling; }
    public void setPaperlessBilling(String paperlessBilling) { this.paperlessBilling = paperlessBilling; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public BigDecimal getMonthlyCharges() { return monthlyCharges; }
    public void setMonthlyCharges(BigDecimal monthlyCharges) { this.monthlyCharges = monthlyCharges; }
    public BigDecimal getTotalCharges() { return totalCharges; }
    public void setTotalCharges(BigDecimal totalCharges) { this.totalCharges = totalCharges; }
    public Integer getActualChurn() { return actualChurn; }
    public void setActualChurn(Integer actualChurn) { this.actualChurn = actualChurn; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
