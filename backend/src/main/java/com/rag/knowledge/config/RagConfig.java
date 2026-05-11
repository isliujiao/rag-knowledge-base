package com.rag.knowledge.config;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.StreamingResponseHandler;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.embedding.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.time.Duration;
import java.util.List;

/**
 * RAG系统核心配置
 */
@Slf4j
@Configuration
public class RagConfig {

    @Value("${rag.llm-provider:mock}")
    private String llmProvider;

    @Value("${rag.api-key:sk-placeholder}")
    private String apiKey;

    @Value("${rag.api-base-url:https://api.openai.com/v1}")
    private String apiBaseUrl;

    @Value("${rag.model-name:gpt-3.5-turbo}")
    private String modelName;

    /**
     * 内存向量存储
     */
    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    /**
     * 本地 Embedding 模型 (all-MiniLM-L6-v2) - 无需API Key
     */
    @Bean
    public EmbeddingModel embeddingModel() {
        log.info("加载本地 Embedding 模型: all-MiniLM-L6-v2");
        return new AllMiniLmL6V2EmbeddingModel();
    }

    /**
     * 同步聊天模型
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        if ("mock".equalsIgnoreCase(llmProvider)) {
            log.info("使用 Mock 聊天模型 (演示模式 - 无需API Key)");
            return new ChatLanguageModel() {
                @Override
                public Response<AiMessage> generate(List<ChatMessage> messages) {
                    String text = messages.isEmpty() ? "" :
                            messages.get(messages.size() - 1).toString();
                    String question = extractQuestion(text);
                    String answer = buildMockAnswer(question);
                    return Response.from(AiMessage.from(answer));
                }

                @Override
                public String generate(String userMessage) {
                    String question = extractQuestion(userMessage);
                    return buildMockAnswer(question);
                }

                private String extractQuestion(String text) {
                    String q = text;
                    if (q.contains("用户问题:")) {
                        q = q.substring(q.lastIndexOf("用户问题:") + 5).trim();
                    }
                    if (q.contains("请给出回答:")) {
                        q = q.substring(0, q.indexOf("请给出回答:")).trim();
                    }
                    return q.length() > 150 ? q.substring(0, 150) + "..." : q;
                }

                private String buildMockAnswer(String question) {
                    return "**【演示模式回答】**\n\n" +
                            "您问的是：「" + question + "」\n\n" +
                            "系统目前运行在 **Mock 模式**，向量检索和文档入库功能完全正常。\n\n" +
                            "要获得真实 AI 回答，请在 `application.yml` 中配置：\n" +
                            "```yaml\nrag:\n  llm-provider: openai\n  api-key: 你的APIKey\n" +
                            "  # 通义千问 base-url:\n  # api-base-url: https://dashscope.aliyuncs.com/compatible-mode/v1\n" +
                            "  # model-name: qwen-plus\n```";
                }
            };
        }

        log.info("使用 OpenAI 兼容聊天模型, baseUrl={}, model={}", apiBaseUrl, modelName);
        return OpenAiChatModel.builder()
                .baseUrl(apiBaseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(0.7)
                .maxTokens(2048)
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * 流式聊天模型
     */
    @Bean
    public StreamingChatLanguageModel streamingChatLanguageModel() {
        if ("mock".equalsIgnoreCase(llmProvider)) {
            log.info("使用 Mock 流式聊天模型 (演示模式)");
            return new StreamingChatLanguageModel() {
                @Override
                public void generate(List<ChatMessage> messages,
                                     StreamingResponseHandler<AiMessage> handler) {
                    String text = messages.isEmpty() ? "" :
                            messages.get(messages.size() - 1).toString();
                    String question = extractQuestion(text);
                    String fullReply = "**【演示模式流式回答】**\n\n" +
                            "您问的是：「" + question + "」\n\n" +
                            "系统目前运行在 **Mock 模式**，文档向量检索功能完全正常。\n\n" +
                            "**如何接入真实大模型？**\n\n" +
                            "修改 `application.yml` 中的配置：\n" +
                            "```yaml\nrag:\n  llm-provider: openai\n  api-key: 你的APIKey\n" +
                            "  api-base-url: https://dashscope.aliyuncs.com/compatible-mode/v1\n" +
                            "  model-name: qwen-plus\n```\n\n" +
                            "重启后端即可获得真实AI回答。✅";

                    // 模拟流式输出
                    new Thread(() -> {
                        try {
                            int step = 3;
                            for (int i = 0; i < fullReply.length(); i += step) {
                                int end = Math.min(i + step, fullReply.length());
                                handler.onNext(fullReply.substring(i, end));
                                Thread.sleep(25);
                            }
                            handler.onComplete(Response.from(AiMessage.from(fullReply)));
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            handler.onError(e);
                        } catch (Exception e) {
                            handler.onError(e);
                        }
                    }).start();
                }

                private String extractQuestion(String text) {
                    String q = text;
                    if (q.contains("用户问题:")) {
                        q = q.substring(q.lastIndexOf("用户问题:") + 5).trim();
                    }
                    if (q.contains("请给出回答:")) {
                        q = q.substring(0, q.indexOf("请给出回答:")).trim();
                    }
                    return q.length() > 100 ? q.substring(0, 100) + "..." : q;
                }
            };
        }

        log.info("使用 OpenAI 兼容流式聊天模型, baseUrl={}, model={}", apiBaseUrl, modelName);
        return OpenAiStreamingChatModel.builder()
                .baseUrl(apiBaseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(0.7)
                .maxTokens(2048)
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    /**
     * 跨域配置 - 允许Vue前端调用
     */
    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}