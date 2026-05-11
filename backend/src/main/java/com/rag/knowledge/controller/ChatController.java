package com.rag.knowledge.controller;

import com.rag.knowledge.model.ChatRequest;
import com.rag.knowledge.model.ChatResponse;
import com.rag.knowledge.service.QaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

/**
 * 问答接口控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final QaService qaService;

    /**
     * 普通问答接口 (同步)
     * POST /api/chat/ask
     */
    @PostMapping("/ask")
    public ResponseEntity<ChatResponse> ask(@RequestBody ChatRequest request) {
        log.info("收到问答请求: {}", request.getQuestion());

        if (request.getQuestion() == null || request.getQuestion().isBlank()) {
            return ResponseEntity.badRequest().body(ChatResponse.builder()
                    .status("error")
                    .errorMessage("问题不能为空")
                    .build());
        }

        try {
            ChatResponse response = qaService.chat(request.getQuestion());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("问答处理失败", e);
            return ResponseEntity.internalServerError().body(ChatResponse.builder()
                    .status("error")
                    .errorMessage("处理失败: " + e.getMessage())
                    .build());
        }
    }

    /**
     * 流式问答接口 (SSE)
     * GET /api/chat/stream?question=xxx
     *
     * 返回Server-Sent Events流, 前端通过EventSource接收
     */
    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamChat(@RequestParam String question) {
        log.info("收到流式问答请求: {}", question);

        if (question == null || question.isBlank()) {
            return Flux.just("[ERROR]问题不能为空[/ERROR]");
        }

        return qaService.streamChat(question)
                .onErrorResume(e -> {
                    log.error("流式问答失败", e);
                    return Flux.just("[ERROR]" + e.getMessage() + "[/ERROR]");
                });
    }
}