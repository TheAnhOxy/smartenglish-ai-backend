package com.englishsmart.aipractice.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AIController {

    @GetMapping
    public String getContent(){
        return "hiAuth";
    }
}
