# RAG 知识库问答系统

基于 **Java 17 + Spring Boot 3 + LangChain4j + Vue 3** 构建的 RAG（检索增强生成）知识库问答系统。

## 系统架构

```
用户提问
  ↓
Vue 前端 (port:3000)
  ↓ HTTP/SSE
Spring Boot API (port:8080)
  ↓
LangChain4j RAG 核心
  ├─ 文档解析 (PDF/DOCX/TXT/MD)
  ├─ 文本分块 (DocumentSplitters)
  ├─ Embedding向量化 (all-MiniLM-L6-v2, 离线)
  ├─ 向量存储 (InMemoryEmbeddingStore)
  ├─ 相似度检索 (Cosine Similarity)
  └─ LLM生成 (OpenAI GPT / 通义千问 / 其他)
```

## 快速开始

### 环境要求

| 工具 | 版本 |
|------|------|
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |

### 1. 配置 API Key

编辑 `backend/src/main/resources/application.yml`:

```yaml
langchain4j:
  open-ai:
    chat-model:
      api-key: sk-your-key-here        # 填入你的OpenAI API Key
      model-name: gpt-3.5-turbo        # 模型名称
```

> **使用国内模型（如通义千问）**:
> ```yaml
> langchain4j:
>   open-ai:
>     chat-model:
>       api-key: sk-xxx
>       base-url: https://dashscope.aliyuncs.com/compatible-mode/v1
>       model-name: qwen-plus
> ```

> **注意**: Embedding 默认使用本地 `all-MiniLM-L6-v2` 模型（无需API Key）。
> 若 `rag.use-local-embedding=false`，则需要配置 `embedding-model.api-key`。

### 2. 启动系统

**Windows:**
```bat
start.bat
```

**Linux/macOS:**
```bash
chmod +x start.sh && ./start.sh
```

**手动启动:**
```bash
# 后端
cd backend && mvn spring-boot:run

# 前端
cd frontend && npm install && npm run dev
```

### 3. 访问系统

打开浏览器访问: **http://localhost:3000**

1. 在左侧「文档库配置」中输入本地文档目录路径
2. 点击「扫描」查看文档，点击「开始索引」向量化入库
3. 在右侧输入框提问，获得基于知识库的智能回答

## API 接口

### 文档管理

```http
POST /api/docs/index
Content-Type: application/json

{
  "docsPath": "C:/knowledge-docs",
  "forceReindex": false
}
```

```http
GET /api/docs/list?path=C:/knowledge-docs
GET /api/docs/status
```

### 问答接口

```http
POST /api/chat/ask
Content-Type: application/json

{
  "question": "文档的主要内容是什么?",
  "docsPath": "C:/knowledge-docs"
}
```

**流式问答 (SSE)**:
```http
GET /api/chat/stream?question=文档的主要内容是什么?
```

## 支持的文档格式

| 格式 | 解析库 |
|------|--------|
| `.pdf` | Apache PDFBox 3.0 |
| `.docx` | Apache POI 5.x |
| `.txt` | Java NIO |
| `.md` | Java NIO |

## 项目结构

```
rag-knowledge-base/
├── backend/                         # Spring Boot 后端
│   ├── src/main/java/com/rag/knowledge/
│   │   ├── RagKnowledgeBaseApplication.java  # 主程序入口
│   │   ├── config/
│   │   │   └── RagConfig.java               # 向量库、Embedding、CORS配置
│   │   ├── controller/
│   │   │   ├── ChatController.java           # 问答API (同步+SSE流式)
│   │   │   └── DocumentController.java       # 文档管理API
│   │   ├── service/
│   │   │   ├── DocumentService.java          # 文档解析+向量化入库
│   │   │   ├── RetrievalService.java         # 向量相似度检索
│   │   │   └── QaService.java               # RAG问答逻辑
│   │   └── model/                           # 请求/响应数据模型
│   └── src/main/resources/
│       └── application.yml                  # 系统配置
│
├── frontend/                        # Vue 3 前端
│   ├── src/
│   │   ├── App.vue                  # 主应用 (布局+对话逻辑)
│   │   ├── main.js                  # 入口文件
│   │   ├── api/index.js             # API调用封装
│   │   ├── components/
│   │   │   ├── DocConfig.vue        # 文档库配置组件
│   │   │   └── ChatMessage.vue      # 消息气泡组件
│   │   └── assets/main.css          # 全局样式
│   ├── index.html
│   ├── vite.config.js
│   └── package.json
│
├── start.bat                        # Windows启动脚本
├── start.sh                         # Linux/macOS启动脚本
└── README.md
```

## 扩展生产部署

### 替换向量数据库 (Chroma)

```xml
<!-- pom.xml -->
<dependency>
  <groupId>dev.langchain4j</groupId>
  <artifactId>langchain4j-chroma</artifactId>
  <version>${langchain4j.version}</version>
</dependency>
```

```java
// RagConfig.java 替换 embeddingStore bean
@Bean
public EmbeddingStore<TextSegment> embeddingStore() {
    return ChromaEmbeddingStore.builder()
        .baseUrl("http://localhost:8000")
        .collectionName("knowledge-base")
        .build();
}
```

### 持久化向量 (重启不丢失)

```java
// InMemoryEmbeddingStore 支持序列化
store.serializeToFile("embeddings.json");
// 启动时加载
InMemoryEmbeddingStore.fromFile("embeddings.json");
```
