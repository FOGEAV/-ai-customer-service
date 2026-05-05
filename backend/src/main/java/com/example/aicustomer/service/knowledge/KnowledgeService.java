package com.example.aicustomer.service.knowledge;

import com.example.aicustomer.config.AppConfig;
import com.example.aicustomer.model.entity.Document;
import com.example.aicustomer.model.entity.KnowledgeBase;
import com.example.aicustomer.repository.DocumentRepository;
import com.example.aicustomer.repository.KnowledgeBaseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeService {

    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final DocumentRepository documentRepository;
    private final DocumentProcessor documentProcessor;
    private final VectorStoreService vectorStoreService;
    private final AppConfig appConfig;

    /**
     * 创建知识库
     */
    @Transactional
    public KnowledgeBase createKnowledgeBase(String name, String description) {
        KnowledgeBase kb = new KnowledgeBase();
        kb.setName(name);
        kb.setDescription(description);
        return knowledgeBaseRepository.save(kb);
    }

    /**
     * 获取知识库列表
     */
    public List<KnowledgeBase> listKnowledgeBases() {
        return knowledgeBaseRepository.findAll();
    }

    /**
     * 上传文档
     */
    @Transactional
    public Document uploadDocument(Long kbId, MultipartFile file) throws IOException {
        // 1. 验证知识库存在
        KnowledgeBase kb = knowledgeBaseRepository.findById(kbId)
                .orElseThrow(() -> new IllegalArgumentException("Knowledge base not found"));

        // 2. 先读取文件内容（因为 transferTo 后临时文件会删除）
        byte[] fileContent = file.getBytes();
        String originalFilename = file.getOriginalFilename();

        // 3. 保存文件到项目目录
        String uploadDir = "uploads/" + kbId;
        Path uploadPath = Paths.get(uploadDir);
        Files.createDirectories(uploadPath);

        String filename = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = uploadPath.resolve(filename);
        Files.write(filePath, fileContent);
        log.info("File saved to: {}", filePath);

        // 4. 创建文档记录
        Document document = new Document();
        document.setKbId(kbId);
        document.setName(originalFilename);
        document.setFilePath(filePath.toString());
        document.setStatus("PENDING");
        document = documentRepository.save(document);

        // 5. 异步处理文档（向量化）
        processDocumentAsync(document, fileContent, originalFilename);

        return document;
    }

    /**
     * 获取文档处理状态
     */
    public Document getDocumentStatus(Long documentId) {
        return documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));
    }

    /**
     * 获取知识库下的文档列表
     */
    public List<Document> listDocuments(Long kbId) {
        return documentRepository.findByKbId(kbId);
    }

    /**
     * 删除知识库及其所有文档
     */
    @Transactional
    public void deleteKnowledgeBase(Long kbId) {
        KnowledgeBase kb = knowledgeBaseRepository.findById(kbId)
                .orElseThrow(() -> new IllegalArgumentException("Knowledge base not found"));

        // 删除知识库下的所有文档
        List<Document> documents = documentRepository.findByKbId(kbId);
        for (Document doc : documents) {
            deleteDocument(doc.getId());
        }

        // 删除知识库
        knowledgeBaseRepository.delete(kb);
    }

    /**
     * 获取文档内容
     */
    public String getDocumentContent(Long documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));

        try {
            Path filePath = Paths.get(doc.getFilePath());
            if (Files.exists(filePath)) {
                byte[] content = Files.readAllBytes(filePath);
                return new String(content, java.nio.charset.StandardCharsets.UTF_8);
            }
            return "文件不存在";
        } catch (IOException e) {
            log.error("Failed to read document content", e);
            return "读取文件失败: " + e.getMessage();
        }
    }

    /**
     * 删除文档
     */
    @Transactional
    public void deleteDocument(Long documentId) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Document not found"));

        // 删除向量数据
        vectorStoreService.deleteVectors(documentId);

        // 删除文件
        try {
            Files.deleteIfExists(Paths.get(doc.getFilePath()));
        } catch (IOException e) {
            log.error("Failed to delete file: {}", doc.getFilePath(), e);
        }

        // 删除记录
        documentRepository.delete(doc);
    }

    /**
     * 异步处理文档
     */
    private void processDocumentAsync(Document document, byte[] fileContent, String filename) {
        // TODO: 使用 @Async 或线程池异步处理
        // 这里先同步处理
        try {
            document.setStatus("PROCESSING");
            documentRepository.save(document);

            // 1. 处理文档，切分文本
            List<DocumentProcessor.TextChunk> chunks = documentProcessor.processDocument(fileContent, filename);

            // 2. 向量化并存储
            vectorStoreService.storeVectors(document.getId(), chunks);

            // 3. 更新状态
            document.setStatus("COMPLETED");
            document.setChunkCount(chunks.size());
            documentRepository.save(document);

            log.info("Document processed successfully: {}, chunks: {}", document.getId(), chunks.size());
        } catch (Exception e) {
            log.error("Failed to process document: {} - Error: {}", document.getId(), e.getMessage(), e);
            document.setStatus("FAILED");
            documentRepository.save(document);
        }
    }
}
