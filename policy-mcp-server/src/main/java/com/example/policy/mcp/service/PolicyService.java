package com.example.policy.mcp.service;

import org.springframework.ai.document.Document;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 政策服务 - 参考 spring-ai-multi-agent-demo
 */
public interface PolicyService {

    /**
     * 上传主文件 + 可选附件，解析并向量化入库
     */
    int ingestFile(MultipartFile file, String policyId, String policyName, String policyDate, String sourceUrl,
                  boolean hasAttachment, MultipartFile[] attachmentFiles);

    /**
     * 上传主文件，解析并向量化入库
     */
    int ingestFile(MultipartFile file, String policyId, String policyName, String policyDate, String sourceUrl);

    /**
     * 向量检索相似政策
     */
    List<Document> search(String query, int topK);
}
