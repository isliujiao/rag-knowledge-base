package com.rag.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 问答请求模型
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChatRequest {

    /** 用户提问内容 */
    private String question;

    /** 文档库路径 (可选, 为空则使用配置文件中的默认路径) */
    private String docsPath;

    /** 会话ID (可选, 用于多轮对话) */
    private String sessionId;
}