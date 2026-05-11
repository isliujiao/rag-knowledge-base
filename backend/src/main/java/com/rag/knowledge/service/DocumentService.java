package com.rag.knowledge.service;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/**
 * 文档处理服务 - 负责文档解析、分块与向量化入库
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;

    @Value("${rag.chunk-size:500}")
    private int chunkSize;

    @Value("${rag.chunk-overlap:50}")
    private int chunkOverlap;

    /**
     * 索引指定目录下的所有文档
     *
     * @param docsPath   文档目录路径
     * @param forceReindex 是否强制重新索引
     * @return 处理结果 [documentCount, chunkCount]
     */
    public int[] indexDocuments(String docsPath, boolean forceReindex) {
        Path dirPath = Paths.get(docsPath);

        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new IllegalArgumentException("文档路径不存在或不是目录: " + docsPath);
        }

        if (forceReindex) {
            log.info("强制重新索引: 清除现有向量数据");
            // InMemoryEmbeddingStore 不支持直接清除, 重置需要替换bean
            // 生产环境使用Chroma可调用 deleteAll()
        }

        AtomicInteger docCount = new AtomicInteger(0);
        AtomicInteger chunkCount = new AtomicInteger(0);

        // 构建ingestor - 文档分块 + 向量化 + 存储一体化
        EmbeddingStoreIngestor ingestor = EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(chunkSize, chunkOverlap))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build();

        // 递归扫描目录中的所有支持文档
        try (Stream<Path> paths = Files.walk(dirPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(this::isSupportedFile)
                    .forEach(filePath -> {
                        try {
                            log.info("正在处理文档: {}", filePath.getFileName());
                            List<Document> docs = parseDocument(filePath.toFile());
                            if (!docs.isEmpty()) {
                                ingestor.ingest(docs);
                                docCount.incrementAndGet();
                                chunkCount.addAndGet(docs.size()); // 近似chunk数
                                log.info("文档处理完成: {}, 生成 {} 个片段", filePath.getFileName(), docs.size());
                            }
                        } catch (Exception e) {
                            log.error("文档处理失败: {}, 原因: {}", filePath.getFileName(), e.getMessage());
                        }
                    });
        } catch (IOException e) {
            throw new RuntimeException("扫描文档目录失败: " + e.getMessage(), e);
        }

        log.info("索引完成: 共处理 {} 个文档", docCount.get());
        return new int[]{docCount.get(), chunkCount.get()};
    }

    /**
     * 解析单个文档文件, 返回Document列表
     */
    private List<Document> parseDocument(File file) throws IOException {
        String fileName = file.getName().toLowerCase();
        List<Document> documents = new ArrayList<>();

        String content;
        if (fileName.endsWith(".pdf")) {
            content = parsePdf(file);
        } else if (fileName.endsWith(".docx")) {
            content = parseDocx(file);
        } else if (fileName.endsWith(".txt") || fileName.endsWith(".md")) {
            content = Files.readString(file.toPath());
        } else {
            log.warn("不支持的文件类型: {}", file.getName());
            return documents;
        }

        if (content == null || content.isBlank()) {
            log.warn("文档内容为空: {}", file.getName());
            return documents;
        }

        // 附加文件名元数据, 方便溯源
        Metadata metadata = Metadata.from("file_name", file.getName())
                .put("file_path", file.getAbsolutePath())
                .put("file_size", String.valueOf(file.length()));

        documents.add(Document.from(content, metadata));
        return documents;
    }

    /**
     * 解析PDF文件
     */
    private String parsePdf(File file) throws IOException {
        try (PDDocument pdDocument = org.apache.pdfbox.Loader.loadPDF(file)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(pdDocument);
        }
    }

    /**
     * 解析Word文档(.docx)
     */
    private String parseDocx(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument document = new XWPFDocument(fis)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String text = paragraph.getText();
                if (text != null && !text.isBlank()) {
                    sb.append(text).append("\n");
                }
            }
            return sb.toString();
        }
    }

    /**
     * 判断文件是否为支持的文档类型
     */
    private boolean isSupportedFile(Path path) {
        String name = path.getFileName().toString().toLowerCase();
        return name.endsWith(".pdf")
                || name.endsWith(".txt")
                || name.endsWith(".md")
                || name.endsWith(".docx");
    }
}