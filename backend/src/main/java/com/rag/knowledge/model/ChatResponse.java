package com.rag.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 问答响应模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatResponse {

    /** 生成的回答 */
    private String answer;

    /** 参考的文档来源列表 */
    private List<DocumentSource> sources;

    /** 响应状态: success / error */
    private String status;

    /** 错误消息 */
    private String errorMessage;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DocumentSource {
        private String fileName;
        private String content;
        private double score;
    }
}