package com.example.llm.service;

import org.springframework.ai.alibaba.client.AlibabaAiClient;
import org.springframework.ai.prompt.Prompt;
import org.springframework.ai.prompt.messages.AssistantMessage;
import org.springframework.ai.prompt.messages.ChatMessage;
import org.springframework.ai.prompt.messages.UserMessage;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConversationService {
    
    private final AlibabaAiClient alibabaAiClient;
    private final Map<String, List<ChatMessage>> conversationHistories;
    
    public ConversationService(AlibabaAiClient alibabaAiClient) {
        this.alibabaAiClient = alibabaAiClient;
        this.conversationHistories = new ConcurrentHashMap<>();
    }
    
    public String chat(String sessionId, String userMessage) {
        // Retrieve or create conversation history
        List<ChatMessage> history = conversationHistories.computeIfAbsent(
            sessionId, 
            k -> new ArrayList<>()
        );
        
        // Add user message to history
        history.add(new UserMessage(userMessage));
        
        // Create chat prompt with history
        Prompt prompt = new Prompt(history);
        
        // Generate response
        String aiMessage = alibabaAiClient.generate(prompt).getResult().getOutput().getContent();
        
        // Add AI response to history
        history.add(new AssistantMessage(aiMessage));
        
        return aiMessage;
    }
    
    public void clearConversation(String sessionId) {
        conversationHistories.remove(sessionId);
    }
}