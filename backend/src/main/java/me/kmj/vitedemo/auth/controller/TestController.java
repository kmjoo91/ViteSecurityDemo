package me.kmj.vitedemo.auth.controller;

import org.apache.logging.log4j.util.Strings;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class TestController {
    @GetMapping("/test")
    public String test(){
        return "test";
    }
    @PostMapping("/test")
    public String post(@RequestBody String text) {
        return Strings.toRootUpperCase(text);
    }

}
