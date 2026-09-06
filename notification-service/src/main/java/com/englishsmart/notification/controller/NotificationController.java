package com.englishsmart.notification.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class NotificationController {

    @GetMapping
    public String getContent(){
        return "hiAuth";
    }
}
