package com.citydt.service.ai;

import com.citydt.config.AiProperties;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Pattern;

/**
 * 市民端系统知识 RAG：启动加载 classpath Markdown → 切块；
 * 有 API Key 时建向量索引，检索失败或未配置时回退词法匹配（便于离线/单测）。
 */
@Service
public class SystemKnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(SystemKnowledgeService.class);
    private static final Pattern HEADING = Pattern.compile("^#{1,3}\\s+(.+)$");

    private final AiProperties aiProperties;
    private final List<KnowledgeChunk> chunks = new ArrayList<>();
    private final AtomicBoolean vectorReady = new AtomicBoolean(false);

    private InMemoryEmbeddingStore<TextSegment> embeddingStore;
    private EmbeddingModel embeddingModel;

    public SystemKnowledgeService(AiProperties aiProperties) {
        this.aiProperties = aiProperties;
    }

    @PostConstruct
    public void init() {
        AiProperties.Rag rag = aiProperties.getRag();
        if (rag == null || !rag.isEnabled()) {
            log.info("系统知识 RAG 已关闭 (app.ai.rag.enabled=false)");
            return;
        }
        try {
            loadCorpus(rag.getClasspathLocation());
            log.info("系统知识语料已加载：{} 个片段", chunks.size());
        } catch (Exception e) {
            log.warn("加载系统知识语料失败：{}", e.getMessage());
            return;
        }
        if (chunks.isEmpty()) {
            log.warn("系统知识语料为空，RAG 检索不可用");
            return;
        }
        tryBuildVectorIndex();
    }

    /** 供测试：清空并注入片段后可选建索引 */
    void resetForTest(List<KnowledgeChunk> testChunks, boolean buildVector) {
        chunks.clear();
        vectorReady.set(false);
        embeddingStore = null;
        embeddingModel = null;
        if (testChunks != null) {
            chunks.addAll(testChunks);
        }
        if (buildVector) {
            tryBuildVectorIndex();
        }
    }

    public boolean isEnabled() {
        return aiProperties.getRag() != null && aiProperties.getRag().isEnabled();
    }

    public int chunkCount() {
        return chunks.size();
    }

    public boolean isVectorReady() {
        return vectorReady.get();
    }

    /**
     * 检索知识片段并格式化为工具可读文本。
     */
    public String search(String query) {
        if (!isEnabled()) {
            return "系统知识库未启用（app.ai.rag.enabled=false）。请根据已知应用能力简要说明，或引导用户打开对应页面。";
        }
        if (chunks.isEmpty()) {
            return "系统知识库暂无语料，无法检索。请引导用户查看底部「附近 / 生活圈 / 提建议 / 我的」等入口。";
        }
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            return "请提供要检索的问题关键词，例如「附近为什么暂无数据」「怎么提建议」。";
        }

        AiProperties.Rag rag = aiProperties.getRag();
        int topK = Math.max(1, rag.getTopK());
        List<KnowledgeChunk> hits = new ArrayList<>();

        if (vectorReady.get() && embeddingModel != null && embeddingStore != null) {
            try {
                hits.addAll(vectorSearch(q, topK, rag.getMinScore()));
            } catch (Exception e) {
                log.warn("向量检索失败，回退词法：{}", e.getMessage());
            }
        }
        if (hits.isEmpty()) {
            hits.addAll(lexicalSearch(q, topK));
        }

        if (hits.isEmpty()) {
            return "知识库未检索到相关说明。请如实告知用户「知识库暂无相关说明」，可引导打开对应 Tab，不要编造市政法规条文。";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("【系统知识检索结果】请依据下列片段回答，并说明依据来自系统说明。\n");
        int i = 1;
        for (KnowledgeChunk hit : hits) {
            sb.append(i++).append(". 来源：").append(hit.source());
            if (hit.title() != null && !hit.title().isBlank()) {
                sb.append(" / ").append(hit.title());
            }
            sb.append('\n').append(hit.text().trim()).append("\n\n");
        }
        return sb.toString().trim();
    }

    private List<KnowledgeChunk> vectorSearch(String query, int topK, double minScore) {
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(topK)
                .minScore(Math.max(0.0, Math.min(1.0, minScore)))
                .build();
        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(request);
        List<KnowledgeChunk> out = new ArrayList<>();
        for (EmbeddingMatch<TextSegment> match : result.matches()) {
            TextSegment seg = match.embedded();
            if (seg == null) {
                continue;
            }
            Metadata md = seg.metadata();
            String source = md != null ? md.getString("source") : "unknown";
            String title = md != null ? md.getString("title") : "";
            out.add(new KnowledgeChunk(source, title, seg.text()));
        }
        return out;
    }

    private List<KnowledgeChunk> lexicalSearch(String query, int topK) {
        String q = query.toLowerCase(Locale.ROOT);
        List<String> tokens = tokenize(q);
        record Scored(KnowledgeChunk chunk, int score) {}
        List<Scored> scored = new ArrayList<>();
        for (KnowledgeChunk chunk : chunks) {
            String hay = (chunk.title() + "\n" + chunk.text()).toLowerCase(Locale.ROOT);
            int score = 0;
            if (hay.contains(q)) {
                score += 50;
            }
            for (String t : tokens) {
                if (t.length() >= 2 && hay.contains(t)) {
                    score += 8;
                }
            }
            if (score > 0) {
                scored.add(new Scored(chunk, score));
            }
        }
        scored.sort(Comparator.comparingInt(Scored::score).reversed());
        List<KnowledgeChunk> out = new ArrayList<>();
        for (int i = 0; i < scored.size() && i < topK; i++) {
            out.add(scored.get(i).chunk());
        }
        return out;
    }

    private static List<String> tokenize(String q) {
        Set<String> set = new LinkedHashSet<>();
        for (String part : q.split("[\\s，。？！、；：,.!?；]+")) {
            String p = part.trim();
            if (!p.isEmpty()) {
                set.add(p);
            }
        }
        // 简单二元字窗，提高中文短句命中
        String compact = q.replaceAll("\\s+", "");
        for (int i = 0; i + 1 < compact.length(); i++) {
            set.add(compact.substring(i, i + 2));
        }
        return new ArrayList<>(set);
    }

    private void tryBuildVectorIndex() {
        String apiKey = aiProperties.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.info("未配置 SILICONFLOW_API_KEY，系统知识 RAG 使用词法检索兜底");
            return;
        }
        AiProperties.Rag rag = aiProperties.getRag();
        try {
            embeddingModel = OpenAiEmbeddingModel.builder()
                    .baseUrl(trimTrailingSlash(aiProperties.getBaseUrl()))
                    .apiKey(apiKey.trim())
                    .modelName(rag.getEmbeddingModel())
                    .timeout(Duration.ofSeconds(Math.max(30, aiProperties.getTimeoutSeconds())))
                    .logRequests(false)
                    .logResponses(false)
                    .build();
            embeddingStore = new InMemoryEmbeddingStore<>();
            List<TextSegment> segments = new ArrayList<>();
            for (KnowledgeChunk chunk : chunks) {
                Metadata md = Metadata.from("source", chunk.source());
                if (chunk.title() != null && !chunk.title().isBlank()) {
                    md.put("title", chunk.title());
                }
                segments.add(TextSegment.from(chunk.displayText(), md));
            }
            // 硅基单次 embedding 数组有上限，分批
            int batch = 16;
            for (int i = 0; i < segments.size(); i += batch) {
                List<TextSegment> part = segments.subList(i, Math.min(i + batch, segments.size()));
                var response = embeddingModel.embedAll(part);
                List<Embedding> embeddings = response.content();
                for (int j = 0; j < part.size(); j++) {
                    embeddingStore.add(embeddings.get(j), part.get(j));
                }
            }
            vectorReady.set(true);
            log.info("系统知识向量索引已就绪：{} 片段，模型={}", chunks.size(), rag.getEmbeddingModel());
        } catch (Exception e) {
            vectorReady.set(false);
            embeddingStore = null;
            embeddingModel = null;
            log.warn("构建系统知识向量索引失败，将使用词法检索：{}", e.getMessage());
        }
    }

    private void loadCorpus(String classpathLocation) throws IOException {
        chunks.clear();
        String loc = classpathLocation == null || classpathLocation.isBlank() ? "rag" : classpathLocation.trim();
        if (loc.startsWith("classpath:")) {
            loc = loc.substring("classpath:".length());
        }
        if (loc.endsWith("/")) {
            loc = loc.substring(0, loc.length() - 1);
        }
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath*:" + loc + "/*.md");
        for (Resource resource : resources) {
            if (!resource.isReadable()) {
                continue;
            }
            String filename = resource.getFilename() != null ? resource.getFilename() : "unknown.md";
            String body = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            chunks.addAll(splitMarkdown(filename, body));
        }
    }

    /** 按 ## / ### 标题切块；无标题则按空行段落合并。 */
    static List<KnowledgeChunk> splitMarkdown(String source, String markdown) {
        List<KnowledgeChunk> out = new ArrayList<>();
        if (markdown == null || markdown.isBlank()) {
            return out;
        }
        String[] lines = markdown.replace("\r\n", "\n").split("\n");
        String currentTitle = "";
        StringBuilder buf = new StringBuilder();
        for (String line : lines) {
            var m = HEADING.matcher(line.trim());
            if (m.matches()) {
                flushChunk(out, source, currentTitle, buf);
                currentTitle = m.group(1).trim();
                buf.setLength(0);
                continue;
            }
            buf.append(line).append('\n');
        }
        flushChunk(out, source, currentTitle, buf);
        return out;
    }

    private static void flushChunk(List<KnowledgeChunk> out, String source, String title, StringBuilder buf) {
        String text = buf.toString().trim();
        if (text.isEmpty() && (title == null || title.isBlank())) {
            return;
        }
        if (text.isEmpty()) {
            return;
        }
        // 过长再按空行拆
        if (text.length() > 900) {
            for (String part : text.split("\n\\s*\n")) {
                String p = part.trim();
                if (!p.isEmpty()) {
                    out.add(new KnowledgeChunk(source, title, p));
                }
            }
        } else {
            out.add(new KnowledgeChunk(source, title, text));
        }
        buf.setLength(0);
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "https://api.siliconflow.cn/v1";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
