package com.example.aicustomer.controller;

import com.example.aicustomer.common.Result;
import com.example.aicustomer.model.entity.Document;
import com.example.aicustomer.model.entity.KnowledgeBase;
import com.example.aicustomer.service.knowledge.KnowledgeService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping("/base")
    public Result<KnowledgeBase> createKnowledgeBase(@RequestBody CreateKbRequest request) {
        KnowledgeBase kb = knowledgeService.createKnowledgeBase(request.getName(), request.getDescription());
        return Result.success(kb);
    }

    @GetMapping("/base/list")
    public Result<List<KnowledgeBase>> listKnowledgeBases() {
        return Result.success(knowledgeService.listKnowledgeBases());
    }

    @DeleteMapping("/base/{id}")
    public Result<Void> deleteKnowledgeBase(@PathVariable Long id) {
        knowledgeService.deleteKnowledgeBase(id);
        return Result.success(null);
    }

    @PostMapping("/document/upload")
    public Result<Document> uploadDocument(
            @RequestParam("kbId") Long kbId,
            @RequestParam("file") MultipartFile file) {
        try {
            Document doc = knowledgeService.uploadDocument(kbId, file);
            return Result.success(doc);
        } catch (Exception e) {
            return Result.error(500, "上传失败: " + e.getMessage());
        }
    }

    @GetMapping("/document/status")
    public Result<Document> getDocumentStatus(@RequestParam Long documentId) {
        return Result.success(knowledgeService.getDocumentStatus(documentId));
    }

    @GetMapping("/document/list")
    public Result<List<Document>> listDocuments(@RequestParam Long kbId) {
        return Result.success(knowledgeService.listDocuments(kbId));
    }

    @GetMapping("/document/{id}/content")
    public Result<String> getDocumentContent(@PathVariable Long id) {
        return Result.success(knowledgeService.getDocumentContent(id));
    }

    @DeleteMapping("/document/{id}")
    public Result<Void> deleteDocument(@PathVariable Long id) {
        knowledgeService.deleteDocument(id);
        return Result.success(null);
    }

    @GetMapping("/test")
    public Result<String> test() {
        return Result.success("Knowledge API is working");
    }

    @Data
    public static class CreateKbRequest {
        private String name;
        private String description;
    }
}
