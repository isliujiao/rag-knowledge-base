package com.rag.knowledge.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.EmbeddingStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 向量检索服务 - 负责基于语义相似度的上下文检索
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RetrievalService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    @Value("${rag.max-results:5}")
    private int maxResults;

    /** 相似度阈值, 低于此值的结果不返回 */
    private static final double MIN_SCORE = 0.5;

    /**
     * 检索与问题最相关的文档片段
     *
     * @param question 用户问题
     * @return 相关文档片段列表 (按相似度降序)
     */
    public List<EmbeddingMatch<TextSegment>> retrieveRelevantSegments(String question) {
        log.debug("开始检索, 问题: {}", question);

        // 1. 将用户问题转为向量
        Embedding questionEmbedding = embeddingModel.embed(question).content();

        // 2. 在向量库中搜索最相近的文档片段
        EmbeddingSearchRequest searchRequest = EmbeddingSearchRequest.builder()
                .queryEmbedding(questionEmbedding)
                .maxResults(maxResults)
                .minScore(MIN_SCORE)
                .build();

        EmbeddingSearchResult<TextSegment> searchResult = embeddingStore.search(searchRequest);
        List<EmbeddingMatch<TextSegment>> matches = searchResult.matches();

        log.debug("检索完成, 找到 {} 个相关片段", matches.size());
        matches.forEach(m -> log.debug("  相似度: {}, 文件: {}",
                String.format("%.3f", m.score()),
                m.embedded().metadata().getString("file_name")));

        return matches;
    }

    /**
     * 将检索结果拼接成上下文字符串
     *
     * @param matches 检索结果
     * @return 格式化的上下文文本
     */
    public String buildContext(List<EmbeddingMatch<TextSegment>> matches) {
        if (matches.isEmpty()) {
            return "";
        }

        return matches.stream()
                .map(match -> {
                    String fileName = match.embedded().metadata().getString("file_name");
                    String content = match.embedded().text();
                    return String.format("[来源: %s]\n%s", fileName != null ? fileName : "未知文件", content);
                })
                .collect(Collectors.joining("\n\n---\n\n"));
    }
}