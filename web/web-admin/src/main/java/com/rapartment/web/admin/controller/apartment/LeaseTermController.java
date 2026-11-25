package com.rapartment.web.admin.controller.apartment;

import com.rapartment.model.entity.LeaseTerm;
import com.rapartment.web.admin.service.LeaseTermService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/admin/term")
public class LeaseTermController {

    @Autowired
    private LeaseTermService service;


    @GetMapping("list")
    public List<LeaseTerm> listLeaseTerm(){
        return service.list();
    }

    @PostMapping("saveOrUpdate")
    public void saveOrUpdate(@RequestBody LeaseTerm leaseTerm){
        service.saveOrUpdate(leaseTerm);
    }

    @DeleteMapping("deleteById")
    public void deleteById(@RequestParam Long id){
        service.removeById(id);
    }


}
