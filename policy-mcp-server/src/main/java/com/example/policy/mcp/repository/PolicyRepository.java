package com.example.policy.mcp.repository;

import com.example.policy.mcp.entity.PolicyDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 政策文档 Repository - 支持向量相似度检索
 */
@Repository
public interface PolicyRepository extends JpaRepository<PolicyDocument, String> {

    /**
     * 向量相似度检索（pgvector cosine distance）
     */
    @Query(value = "SELECT * FROM policy_document " +
            "ORDER BY embedding <=> CAST(:embedding AS vector) " +
            "LIMIT :limit", nativeQuery = true)
    List<PolicyDocument> findSimilar(@Param("embedding") String embedding, @Param("limit") int limit);

    /**
     * 按政策名称搜索
     */
    List<PolicyDocument> findByPolicyNameContaining(String keyword);
}
