package com.rag.knowledge.service;

import com.rag.knowledge.model.ChatResponse;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.chat.StreamingChatLanguageModel;
import dev.langchain4j.model.input.Prompt;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 问答服务 - 整合检索结果与LLM生成最终回答
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QaService {

    private final RetrievalService retrievalService;
    private final ChatLanguageModel chatLanguageModel;
    private final StreamingChatLanguageModel streamingChatLanguageModel;

    /**
     * RAG Prompt模板 - 基于检索上下文回答问题
     */
    private static final PromptTemplate RAG_PROMPT_TEMPLATE = PromptTemplate.from("""
            你是一个专业的知识库问答助手。请根据以下从知识库中检索到的相关内容来回答用户的问题。
            
            如果检索到的内容能够回答问题, 请基于这些内容给出准确、详细的回答。
            如果检索到的内容与问题不相关或内容不足以回答问题, 请如实告知用户, 不要编造信息。
            
            === 检索到的相关内容 ===
            {{context}}
            ======================
            
            用户问题: {{question}}
            
            请给出回答:
            """);

    /**
     * 无检索结果时的Prompt
     */
    private static final String NO_CONTEXT_PROMPT = """
            你是一个知识库问答助手。用户询问了一个问题, 但在知识库中没有找到相关内容。
            请礼貌地告知用户知识库中暂无相关信息, 并建议他们检查文档路径是否正确或上传相关文档。
            
            用户问题: %s
            """;

    /**
     * 普通问答 (非流式)
     */
    public ChatResponse chat(String question) {
        log.info("收到问题: {}", question);

        List<EmbeddingMatch<TextSegment>> matches = retrievalService.retrieveRelevantSegments(question);

        List<ChatResponse.DocumentSource> sources = matches.stream()
                .map(m -> ChatResponse.DocumentSource.builder()
                        .fileName(m.embedded().metadata().getString("file_name"))
                        .content(m.embedded().text().substring(0, Math.min(200, m.embedded().text().length())) + "...")
                        .score(m.score())
                        .build())
                .collect(Collectors.toList());

        String answer;

        if (matches.isEmpty()) {
            log.info("未找到相关文档, 使用无上下文回答");
            answer = chatLanguageModel.generate(String.format(NO_CONTEXT_PROMPT, question));
        } else {
            String context = retrievalService.buildContext(matches);
            Prompt prompt = RAG_PROMPT_TEMPLATE.apply(Map.of(
                    "context", context,
                    "question", question
            ));
            log.debug("发送给LLM的Prompt长度: {} 字符", prompt.text().length());
            answer = chatLanguageModel.generate(prompt.text());
        }

        return ChatResponse.builder()
                .answer(answer)
                .sources(sources)
                .status("success")
                .build();
    }

    /**
     * 流式问答 - 使用SSE实时推送token
     */
    public Flux<String> streamChat(String question) {
        return Flux.create(sink -> {
            try {
                List<EmbeddingMatch<TextSegment>> matches = retrievalService.retrieveRelevantSegments(question);

                String promptText;
                if (matches.isEmpty()) {
                    promptText = String.format(NO_CONTEXT_PROMPT, question);
                } else {
                    String context = retrievalService.buildContext(matches);
                    promptText = RAG_PROMPT_TEMPLATE.apply(Map.of(
                            "context", context,
                            "question", question
                    )).text();
                }

                // 先推送sources信息
                if (!matches.isEmpty()) {
                    String sourcesJson = buildSourcesJson(matches);
                    sink.next("[SOURCES]" + sourcesJson + "[/SOURCES]");
                }

                // 流式生成回答
                List<dev.langchain4j.data.message.ChatMessage> messages =
                        List.of(UserMessage.from(promptText));

                streamingChatLanguageModel.generate(messages,
                        new dev.langchain4j.model.StreamingResponseHandler<>() {
                            @Override
                            public void onNext(String token) {
                                sink.next(token);
                            }

                            @Override
                            public void onComplete(Response<dev.langchain4j.data.message.AiMessage> response) {
                                sink.next("[DONE]");
                                sink.complete();
                            }

                            @Override
                            public void onError(Throwable error) {
                                log.error("LLM流式生成错误", error);
                                sink.next("[ERROR]" + error.getMessage() + "[/ERROR]");
                                sink.complete();
                            }
                        });

            } catch (Exception e) {
                log.error("流式问答处理失败", e);
                sink.next("[ERROR]" + e.getMessage() + "[/ERROR]");
                sink.complete();
            }
        });
    }

    private String buildSourcesJson(List<EmbeddingMatch<TextSegment>> matches) {
        return matches.stream()
                .map(m -> String.format("{\"file\":\"%s\",\"score\":%.3f}",
                        m.embedded().metadata().getString("file_name"),
                        m.score()))
                .collect(Collectors.joining(",", "[", "]"));
    }
}