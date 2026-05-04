package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.config.AppConfig;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class DocumentProcessor {

    private final AppConfig appConfig;

    public DocumentProcessor(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    /**
     * 处理文档，返回切分后的文本块
     */
    public List<TextChunk> processDocument(MultipartFile file) throws IOException {
        String content = extractText(file);
        return splitText(content, file.getOriginalFilename());
    }

    /**
     * 提取文本内容
     */
    private String extractText(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new IllegalArgumentException("Filename is null");
        }

        String extension = getExtension(filename).toLowerCase();
        return switch (extension) {
            case "txt", "md" -> extractPlainText(file);
            case "pdf" -> extractPdf(file);
            case "doc", "docx" -> extractWord(file);
            default -> throw new IllegalArgumentException("Unsupported file type: " + extension);
        };
    }

    private String extractPlainText(MultipartFile file) throws IOException {
        return new String(file.getBytes(), StandardCharsets.UTF_8);
    }

    private String extractPdf(MultipartFile file) throws IOException {
        // TODO: 使用 Apache PDFBox 提取 PDF 文本
        // 这里先返回简单实现
        log.warn("PDF extraction not implemented yet, returning empty content");
        return "";
    }

    private String extractWord(MultipartFile file) throws IOException {
        // TODO: 使用 Apache POI 提取 Word 文本
        // 这里先返回简单实现
        log.warn("Word extraction not implemented yet, returning empty content");
        return "";
    }

    /**
     * 文本切分
     */
    private List<TextChunk> splitText(String content, String source) {
        int chunkSize = appConfig.getKnowledge().getChunkSize();
        int overlap = appConfig.getKnowledge().getChunkOverlap();

        List<TextChunk> chunks = new ArrayList<>();
        String[] paragraphs = content.split("\n\n+");

        StringBuilder currentChunk = new StringBuilder();
        int chunkIndex = 0;

        for (String paragraph : paragraphs) {
            paragraph = paragraph.trim();
            if (paragraph.isEmpty()) {
                continue;
            }

            if (currentChunk.length() + paragraph.length() > chunkSize && currentChunk.length() > 0) {
                // 保存当前块
                chunks.add(new TextChunk(
                        currentChunk.toString().trim(),
                        source,
                        chunkIndex++
                ));

                // 保留重叠部分
                String overlapText = getOverlapText(currentChunk.toString(), overlap);
                currentChunk = new StringBuilder(overlapText);
            }

            currentChunk.append(paragraph).append("\n\n");
        }

        // 保存最后一块
        if (currentChunk.length() > 0) {
            chunks.add(new TextChunk(
                    currentChunk.toString().trim(),
                    source,
                    chunkIndex
            ));
        }

        return chunks;
    }

    private String getOverlapText(String text, int overlap) {
        if (text.length() <= overlap) {
            return text;
        }
        return text.substring(text.length() - overlap);
    }

    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1) {
            return "";
        }
        return filename.substring(lastDot + 1);
    }

    /**
     * 文本块
     */
    @Data
    public static class TextChunk {
        private final String content;
        private final String source;
        private final int index;
    }
}
