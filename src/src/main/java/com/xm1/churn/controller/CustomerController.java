package com.xm1.churn.controller;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xm1.churn.entity.Customer;
import com.xm1.churn.exception.BizException;
import com.xm1.churn.mapper.CustomerMapper;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 客户管理接口（P3-4）：
 * GET /api/customers              分页 + 按客户编号模糊搜索 + 按合同类型筛选
 * GET /api/customers/{customerID} 客户详情
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerMapper customerMapper;

    public CustomerController(CustomerMapper customerMapper) {
        this.customerMapper = customerMapper;
    }

    @GetMapping
    public Map<String, Object> list(@RequestParam(defaultValue = "1") long page,
                                    @RequestParam(defaultValue = "10") long size,
                                    @RequestParam(required = false) String keyword,
                                    @RequestParam(required = false) String contract) {
        Page<Customer> p = new Page<>(Math.max(page, 1), Math.min(Math.max(size, 1), 200));
        var wrapper = Wrappers.<Customer>lambdaQuery()
                .like(StringUtils.hasText(keyword), Customer::getCustomerID, keyword)
                .eq(StringUtils.hasText(contract), Customer::getContract, contract)
                .orderByAsc(Customer::getCustomerID);
        customerMapper.selectPage(p, wrapper);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", p.getTotal());
        out.put("page", p.getCurrent());
        out.put("size", p.getSize());
        out.put("records", p.getRecords());
        return out;
    }

    @GetMapping("/{customerID}")
    public Customer detail(@PathVariable String customerID) {
        Customer c = customerMapper.selectById(customerID);
        if (c == null) {
            throw new BizException(404, "客户不存在：" + customerID);
        }
        return c;
    }
}
