package com.rag.knowledge.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文档入库请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IndexRequest {

    /** 要索引的文档目录路径 */
    private String docsPath;

    /** 是否强制重新索引 (清除旧数据) */
    private boolean forceReindex;
}
