package com.rapartment.web.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin")
public class PingController {
    @GetMapping("/ping")
    public String ping(){
        return "pong";
    }
}
