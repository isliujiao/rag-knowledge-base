package com.rag.knowledge.controller;

import com.rag.knowledge.model.IndexRequest;
import com.rag.knowledge.model.IndexResult;
import com.rag.knowledge.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * 文档管理接口控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/docs")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @Value("${rag.docs-path:C:/knowledge-docs}")
    private String defaultDocsPath;

    /**
     * 触发文档索引 (将文档向量化入库)
     * POST /api/docs/index
     */
    @PostMapping("/index")
    public ResponseEntity<IndexResult> indexDocuments(@RequestBody IndexRequest request) {
        String docsPath = (request.getDocsPath() != null && !request.getDocsPath().isBlank())
                ? request.getDocsPath()
                : defaultDocsPath;

        log.info("开始索引文档, 路径: {}", docsPath);
        long startTime = System.currentTimeMillis();

        try {
            int[] result = documentService.indexDocuments(docsPath, request.isForceReindex());
            long elapsed = System.currentTimeMillis() - startTime;

            return ResponseEntity.ok(IndexResult.builder()
                    .success(true)
                    .documentCount(result[0])
                    .chunkCount(result[1])
                    .docsPath(docsPath)
                    .message(String.format("成功索引 %d 个文档, 生成 %d 个向量片段", result[0], result[1]))
                    .elapsedMs(elapsed)
                    .build());

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(IndexResult.builder()
                    .success(false)
                    .message(e.getMessage())
                    .build());
        } catch (Exception e) {
            log.error("文档索引失败", e);
            return ResponseEntity.internalServerError().body(IndexResult.builder()
                    .success(false)
                    .message("索引失败: " + e.getMessage())
                    .build());
        }
    }

    /**
     * 列出指定目录下的文档
     * GET /api/docs/list?path=xxx
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listDocuments(
            @RequestParam(required = false) String path) {

        String docsPath = (path != null && !path.isBlank()) ? path : defaultDocsPath;
        File dir = new File(docsPath);

        Map<String, Object> result = new HashMap<>();
        result.put("path", docsPath);

        if (!dir.exists() || !dir.isDirectory()) {
            result.put("exists", false);
            result.put("files", new String[0]);
            return ResponseEntity.ok(result);
        }

        File[] files = dir.listFiles(f ->
                f.isFile() && (
                        f.getName().endsWith(".pdf") ||
                                f.getName().endsWith(".txt") ||
                                f.getName().endsWith(".md") ||
                                f.getName().endsWith(".docx")
                )
        );

        result.put("exists", true);
        result.put("files", files != null ? Arrays.stream(files)
                .map(f -> Map.of(
                        "name", f.getName(),
                        "size", f.length(),
                        "lastModified", f.lastModified()
                ))
                .toList() : new Object[0]);

        return ResponseEntity.ok(result);
    }

    /**
     * 获取当前系统状态
     * GET /api/docs/status
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("defaultDocsPath", defaultDocsPath);
        status.put("status", "running");
        return ResponseEntity.ok(status);
    }
}