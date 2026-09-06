package com.englishsmart.teacher.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TeacherController {

    @GetMapping
    public String getContent(){
        return "hiAuth";
    }
}
