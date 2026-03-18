package com.example.policy.mcp.controller;

import com.example.policy.mcp.dto.PolicySearchResult;
import com.example.policy.mcp.service.PolicyService;
import org.springframework.ai.document.Document;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 政策 API 控制器 - 参考 spring-ai-multi-agent-demo AdminPolicyController
 * POST /api/policy/import - 文件上传解析并向量化
 * GET  /api/policy/search?q=xxx - 向量检索
 */
@RestController
@RequestMapping("/api/policy")
public class PolicyController {

    private final PolicyService policyService;

    public PolicyController(PolicyService policyService) {
        this.policyService = policyService;
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> importPolicy(
            @RequestParam("file") MultipartFile file,
            @RequestParam("policyName") String policyName,
            @RequestParam(value = "policyId", required = false) String policyId,
            @RequestParam(value = "policyDate", required = false) String policyDate,
            @RequestParam(value = "sourceUrl", required = false) String sourceUrl,
            @RequestParam(value = "hasAttachment", required = false) Boolean hasAttachment,
            @RequestParam(value = "attachmentFiles", required = false) MultipartFile[] attachmentFiles) {
        try {
            boolean withAttachments = Boolean.TRUE.equals(hasAttachment) && attachmentFiles != null && attachmentFiles.length > 0;
            int count = policyService.ingestFile(file, policyId, policyName, policyDate, sourceUrl, withAttachments,
                    withAttachments ? attachmentFiles : null);
            return ResponseEntity.ok(Map.of("ingestedClauseCount", count, "vectorEnabled", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/search")
    public ResponseEntity<List<PolicySearchResult>> search(@RequestParam("q") String query,
                                                           @RequestParam(value = "topK", defaultValue = "50") int topK) {
        List<Document> docs = policyService.search(query, topK);
        List<PolicySearchResult> result = docs.stream()
                .map(PolicySearchResult::from)
                .collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }
}
