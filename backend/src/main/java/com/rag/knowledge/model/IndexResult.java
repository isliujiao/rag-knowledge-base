package com.rag.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档入库结果
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IndexResult {

    /** 是否成功 */
    private boolean success;

    /** 处理的文档数量 */
    private int documentCount;

    /** 生成的向量块数量 */
    private int chunkCount;

    /** 处理的目录路径 */
    private String docsPath;

    /** 消息 */
    private String message;

    /** 耗时(ms) */
    private long elapsedMs;
}