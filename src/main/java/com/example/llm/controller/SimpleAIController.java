package com.example.llm.controller;

import org.springframework.ai.alibaba.client.AlibabaAiClient;
import org.springframework.ai.prompt.Prompt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SimpleAIController {
    
    private final AlibabaAiClient alibabaAiClient;
    
    public SimpleAIController(AlibabaAiClient alibabaAiClient) {
        this.alibabaAiClient = alibabaAiClient;
    }
    
    @GetMapping("/generate")
    public String generateText(@RequestParam String prompt) {
        Prompt p = new Prompt(prompt);
        return alibabaAiClient.generate(p).getResult().getOutput().getContent();
    }
}