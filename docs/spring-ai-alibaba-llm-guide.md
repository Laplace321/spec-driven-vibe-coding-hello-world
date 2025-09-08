# Spring AI Alibaba LLM Conversation Framework Guide

This guide provides comprehensive instructions for setting up and using the Spring AI Alibaba LLM conversation framework. This framework enables developers to integrate large language models from Alibaba Cloud into their applications with minimal configuration.

## 1. Project Setup and Dependencies

### Maven Dependencies

To get started, add the following dependencies to your `pom.xml`:

```xml
<dependencies>
    <!-- Spring Boot Starter -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter</artifactId>
    </dependency>
    
    <!-- Spring AI Alibaba LLM Starter -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-ai</artifactId>
        <version>1.0.0</version>
    </dependency>
    
    <!-- For web applications -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
</dependencies>
```

### Gradle Dependencies

If you're using Gradle, add these dependencies to your `build.gradle`:

```gradle
dependencies {
    implementation 'org.springframework.boot:spring-boot-starter'
    implementation 'com.alibaba.cloud:spring-cloud-starter-alibaba-ai:1.0.0'
    implementation 'org.springframework.boot:spring-boot-starter-web'
}
```

### Required Java Version

The framework requires Java 17 or higher. Ensure your project is configured accordingly:

```xml
<properties>
    <java.version>17</java.version>
    <spring-boot.version>3.1.0</spring-boot.version>
</properties>
```

## 2. Configuration Requirements

### Application Properties

Configure your Alibaba Cloud credentials and LLM settings in `application.yml`:

```yaml
spring:
  ai:
    alibaba:
      api-key: ${ALIBABA_API_KEY}
      endpoint: https://dashscope.aliyuncs.com/api/v1
      model: qwen-plus
      
logging:
  level:
    com.alibaba.cloud.ai: DEBUG
```

### Environment Variables

Set your Alibaba Cloud API key as an environment variable:

```bash
export ALIBABA_API_KEY=your_alibaba_cloud_api_key_here
```

### Configuration Properties Reference

| Property | Description | Default Value |
|---------|-------------|---------------|
| `spring.ai.alibaba.api-key` | Your Alibaba Cloud API key | Required |
| `spring.ai.alibaba.endpoint` | API endpoint URL | `https://dashscope.aliyuncs.com/api/v1` |
| `spring.ai.alibaba.model` | Model identifier | `qwen-plus` |
| `spring.ai.alibaba.temperature` | Sampling temperature | `0.7` |
| `spring.ai.alibaba.max-tokens` | Maximum tokens to generate | `1000` |

## 3. Basic Usage Examples

### Simple Text Generation

```java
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
```

### Using Prompt Templates

```java
@Service
public class AIPromptService {
    
    private final AlibabaAiClient alibabaAiClient;
    
    public AIPromptService(AlibabaAiClient alibabaAiClient) {
        this.alibabaAiClient = alibabaAiClient;
    }
    
    public String generateStory(String genre, String character) {
        PromptTemplate promptTemplate = new PromptTemplate(
            "Write a short {genre} story featuring {character} as the main protagonist."
        );
        
        Prompt prompt = promptTemplate.create(Map.of(
            "genre", genre,
            "character", character
        ));
        
        return alibabaAiClient.generate(prompt).getResult().getOutput().getContent();
    }
}
```

## 4. Conversation Management

### Stateful Conversations

For maintaining conversation context, use the `ConversationService`:

```java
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
        ChatResponse response = alibabaAiClient.chat(prompt);
        String aiMessage = response.getResult().getOutput().getContent();
        
        // Add AI response to history
        history.add(new AssistantMessage(aiMessage));
        
        return aiMessage;
    }
    
    public void clearConversation(String sessionId) {
        conversationHistories.remove(sessionId);
    }
}
```

### REST Controller for Conversations

```java
@RestController
@RequestMapping("/api/conversation")
public class ConversationController {
    
    private final ConversationService conversationService;
    
    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }
    
    @PostMapping("/chat")
    public ResponseEntity<String> chat(
            @RequestParam String sessionId,
            @RequestParam String message) {
        try {
            String response = conversationService.chat(sessionId, message);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }
    
    @DeleteMapping("/clear")
    public ResponseEntity<Void> clear(@RequestParam String sessionId) {
        conversationService.clearConversation(sessionId);
        return ResponseEntity.ok().build();
    }
}
```

### Streaming Responses

For real-time conversation experiences, use streaming:

```java
@RestController
public class StreamingController {
    
    private final AlibabaAiStreamingClient streamingClient;
    
    public StreamingController(AlibabaAiStreamingClient streamingClient) {
        this.streamingClient = streamingClient;
    }
    
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamResponse(@RequestParam String prompt) {
        Prompt p = new Prompt(prompt);
        return streamingClient.stream(p)
            .map(chatResponse -> chatResponse.getResult().getOutput().getContent());
    }
}
```

## 5. Error Handling

### Common Exception Handling

Implement global exception handling for AI-related errors:

```java
@ControllerAdvice
public class AIExceptionHandler {
    
    @ExceptionHandler(AiException.class)
    public ResponseEntity<ErrorResponse> handleAiException(AiException ex) {
        ErrorResponse error = new ErrorResponse(
            "AI_SERVICE_ERROR",
            ex.getMessage(),
            System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
    }
    
    @ExceptionHandler(HttpClientErrorException.class)
    public ResponseEntity<ErrorResponse> handleHttpClientError(HttpClientErrorException ex) {
        ErrorResponse error = new ErrorResponse(
            "API_CONNECTION_ERROR",
            "Failed to connect to AI service: " + ex.getMessage(),
            System.currentTimeMillis()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error);
    }
}
```

### Error Response Model

```java
public class ErrorResponse {
    private String code;
    private String message;
    private long timestamp;
    
    public ErrorResponse(String code, String message, long timestamp) {
        this.code = code;
        this.message = message;
        this.timestamp = timestamp;
    }
    
    // Getters and setters
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
```

### Retry Mechanism

Implement retry logic for transient failures:

```java
@Service
public class ResilientAIService {
    
    private final AlibabaAiClient alibabaAiClient;
    
    public ResilientAIService(AlibabaAiClient alibabaAiClient) {
        this.alibabaAiClient = alibabaAiClient;
    }
    
    @Retryable(
        value = { AiException.class, HttpClientErrorException.class },
        maxAttempts = 3,
        backoff = @Backoff(delay = 1000, multiplier = 2)
    )
    public String generateWithRetry(Prompt prompt) {
        return alibabaAiClient.generate(prompt).getResult().getOutput().getContent();
    }
    
    @Recover
    public String recover(AiException ex, Prompt prompt) {
        return "Sorry, I'm unable to process your request right now. Please try again later.";
    }
}
```

## Best Practices

1. **API Key Security**: Never hardcode API keys in your source code. Use environment variables or secure configuration management.

2. **Rate Limiting**: Implement rate limiting to prevent overwhelming the AI service:
   ```java
   @RateLimiter(name = "ai-service")
   public String generateText(String prompt) {
       // AI generation logic
   }
   ```

3. **Input Validation**: Always validate and sanitize user inputs before sending to the AI service.

4. **Context Management**: Keep conversation histories to a reasonable size to control costs and maintain performance.

5. **Monitoring**: Log AI interactions for monitoring and debugging purposes:
   ```java
   log.info("AI request: {}", prompt);
   log.info("AI response: {}", response);
   ```

## Next Steps

1. Explore advanced features like function calling and tool usage
2. Implement custom model configurations for specific use cases
3. Set up comprehensive monitoring and logging
4. Add user authentication and session management for multi-user applications

For more detailed information, refer to the official Alibaba Cloud documentation and Spring AI reference documentation.