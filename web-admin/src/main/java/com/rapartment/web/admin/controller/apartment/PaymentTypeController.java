package com.rapartment.web.admin.controller.apartment;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.rapartment.model.entity.PaymentType;
import com.rapartment.web.admin.service.PaymentTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController                              // 返回值直接写响应体（JSON）
@RequestMapping("/admin/payment")            // 类级路径前缀
public class PaymentTypeController {

    @Autowired                               // 注入容器里的 ServiceImpl 实例
    private PaymentTypeService service;

    @GetMapping("list")                      // GET /admin/payment/list
    public List<PaymentType> list() {
        return service.list();               // IService 白得的方法
    }

    @PostMapping("saveOrUpdate")             // POST /admin/payment/saveOrUpdate
    public void saveOrUpdate(@RequestBody PaymentType paymentType) {
        service.saveOrUpdate(paymentType);   // 有 id 走 UPDATE，无 id 走 INSERT
    }

    @DeleteMapping("deleteById")             // DELETE /admin/payment/deleteById?id=1
    public void deleteById(@RequestParam Long id) {
        service.removeById(id);              // 配合 @TableLogic 自动变 UPDATE is_deleted
    }

    @GetMapping("page")
    public Page<PaymentType> page(@RequestParam Long current, @RequestParam Long size) {
        return service.page(new Page<>(current, size), null);
    }
}