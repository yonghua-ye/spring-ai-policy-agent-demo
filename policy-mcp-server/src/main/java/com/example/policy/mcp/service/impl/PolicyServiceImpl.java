package com.example.policy.mcp.service.impl;

import com.example.policy.mcp.model.PolicyClauseInput;
import com.example.policy.mcp.service.PolicyService;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 政策服务实现 - 参考 spring-ai-multi-agent-demo PolicyFileIngestService
 * 支持 PDF/TXT/MD/DOCX/CSV/XLSX，按条款分块后向量化入库
 */
@Service
public class PolicyServiceImpl implements PolicyService {

    private static final String CN_NUM = "一二三四五六七八九十百千万零〇两0-9";
    private static final Pattern ARTICLE_BLOCK_PATTERN = Pattern.compile(
            "(第\\s*[" + CN_NUM + "]+\\s*条[\\s\\S]*?)(?=第\\s*[" + CN_NUM + "]+\\s*条|$)"
    );
    private static final Pattern ARTICLE_TITLE_PATTERN = Pattern.compile(
            "^第\\s*[" + CN_NUM + "]+\\s*条[^\\n]{0,40}"
    );
    private static final Pattern LINE_HEADING_PATTERN = Pattern.compile(
            "^\\s*(第\\s*[" + CN_NUM + "]+\\s*条[^\\n]*|[一二三四五六七八九十]+[、.．][^\\n]*|\\d+[、.．][^\\n]*)\\s*$"
    );

    private final VectorStore vectorStore;

    public PolicyServiceImpl(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    @Override
    public int ingestFile(MultipartFile file, String policyId, String policyName, String policyDate, String sourceUrl,
                         boolean hasAttachment, MultipartFile[] attachmentFiles) {
        int mainCount = ingestFile(file, policyId, policyName, policyDate, sourceUrl);
        if (!hasAttachment || attachmentFiles == null || attachmentFiles.length == 0) {
            return mainCount;
        }
        String filename = file.getOriginalFilename() == null ? "policy.txt" : file.getOriginalFilename();
        String finalPolicyName = StringUtils.hasText(policyName) ? policyName.trim() : baseName(filename);
        String resolvedPolicyId = StringUtils.hasText(policyId) ? policyId.trim() : buildDefaultPolicyId(filename, policyDate, finalPolicyName);
        int attachmentCount = 0;
        for (MultipartFile att : attachmentFiles) {
            if (att == null || att.isEmpty()) continue;
            attachmentCount += ingestOneAttachment(att, resolvedPolicyId, finalPolicyName);
        }
        return mainCount + attachmentCount;
    }

    private int ingestOneAttachment(MultipartFile att, String policyId, String policyName) {
        String attFilename = att.getOriginalFilename() == null ? "attachment" : att.getOriginalFilename();
        String attName = baseName(attFilename);
        List<PolicyClauseInput> clauses = parseFileByExtension(att, attFilename);
        if (clauses.isEmpty()) return 0;
        return addToVectorStore(policyId, policyName, attName, null, null, clauses, "attachment", attName);
    }

    @Override
    public int ingestFile(MultipartFile file, String policyId, String policyName, String policyDate, String sourceUrl) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("file is required");
        }
        String filename = file.getOriginalFilename() == null ? "policy.txt" : file.getOriginalFilename();
        String finalPolicyName = StringUtils.hasText(policyName) ? policyName.trim() : baseName(filename);
        if (!StringUtils.hasText(finalPolicyName)) {
            throw new IllegalArgumentException("policyName is required");
        }
        String ext = extension(filename);
        List<PolicyClauseInput> clauses = parseFileByExtension(file, filename);
        if (clauses.isEmpty()) {
            throw new IllegalArgumentException("no readable policy content extracted");
        }
        String resolvedPolicyId = StringUtils.hasText(policyId) ? policyId.trim() : buildDefaultPolicyId(filename, policyDate, finalPolicyName);
        return addToVectorStore(resolvedPolicyId, finalPolicyName, filename, policyDate, sourceUrl, clauses, "policy", null);
    }

    private List<PolicyClauseInput> parseFileByExtension(MultipartFile file, String filename) {
        String ext = extension(filename);
        return switch (ext) {
            case "pdf" -> parsePdf(file, filename);
            case "txt", "md" -> parseText(file, filename);
            case "docx" -> parseDocx(file);
            case "csv" -> parseCsvProductList(file);
            case "xlsx" -> parseExcelProductList(file);
            default -> throw new IllegalArgumentException("unsupported file type: " + ext + ", supported: pdf/txt/md/docx/csv/xlsx");
        };
    }

    private List<PolicyClauseInput> parsePdf(MultipartFile file, String filename) {
        try {
            ByteArrayResource resource = namedResource(file.getBytes(), filename);
            List<Document> docs = new PagePdfDocumentReader(resource).get();
            StringBuilder fullText = new StringBuilder();
            for (Document doc : docs) {
                String content = safeText(doc.getText());
                if (StringUtils.hasText(content)) fullText.append(content).append("\n\n");
            }
            return splitIntoClauses(fullText.toString());
        } catch (IOException ex) {
            throw new IllegalArgumentException("failed to read pdf file", ex);
        }
    }

    private List<PolicyClauseInput> parseText(MultipartFile file, String filename) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            return splitIntoClauses(content);
        } catch (IOException ex) {
            throw new IllegalArgumentException("failed to read text file", ex);
        }
    }

    private List<PolicyClauseInput> parseDocx(MultipartFile file) {
        try (InputStream in = file.getInputStream(); XWPFDocument doc = new XWPFDocument(in)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph p : doc.getParagraphs()) {
                String text = safeText(p.getText());
                if (StringUtils.hasText(text)) sb.append(text).append("\n");
            }
            return splitIntoClauses(sb.toString());
        } catch (IOException ex) {
            throw new IllegalArgumentException("failed to read docx file", ex);
        }
    }

    private List<PolicyClauseInput> parseCsvProductList(MultipartFile file) {
        List<PolicyClauseInput> clauses = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            int rowIndex = 0;
            while ((line = reader.readLine()) != null) {
                rowIndex++;
                String firstCell = parseCsvFirstCell(line);
                if (!StringUtils.hasText(firstCell)) continue;
                if (rowIndex == 1 && isHeaderRow(firstCell)) continue;
                clauses.add(buildProductClause(firstCell));
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("failed to read csv file", ex);
        }
        return clauses;
    }

    private String parseCsvFirstCell(String line) {
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return "";
        if (trimmed.startsWith("\"")) {
            int end = trimmed.indexOf('"', 1);
            if (end > 0) return trimmed.substring(1, end).trim();
        }
        int comma = trimmed.indexOf(',');
        return (comma >= 0 ? trimmed.substring(0, comma) : trimmed).trim();
    }

    private boolean isHeaderRow(String firstCell) {
        String lower = firstCell.toLowerCase(Locale.ROOT);
        return lower.contains("商品") || lower.contains("名称") || lower.contains("序号")
                || lower.contains("品名") || "id".equals(lower) || "name".equals(lower);
    }

    private List<PolicyClauseInput> parseExcelProductList(MultipartFile file) {
        List<PolicyClauseInput> clauses = new ArrayList<>();
        try (InputStream in = file.getInputStream(); XSSFWorkbook workbook = new XSSFWorkbook(in)) {
            Sheet sheet = workbook.getSheetAt(0);
            if (sheet == null) return clauses;
            for (int i = 0; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String productName = safeText(getCellString(row.getCell(0)));
                if (!StringUtils.hasText(productName)) continue;
                if (i == 0 && isHeaderRow(productName)) continue;
                clauses.add(buildProductClause(productName));
            }
        } catch (IOException ex) {
            throw new IllegalArgumentException("failed to read xlsx file", ex);
        }
        return clauses;
    }

    private String getCellString(org.apache.poi.ss.usermodel.Cell cell) {
        if (cell == null) return "";
        return switch (cell.getCellType()) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> "";
        };
    }

    private PolicyClauseInput buildProductClause(String productName) {
        PolicyClauseInput clause = new PolicyClauseInput();
        clause.setClause("免税商品-" + productName);
        clause.setContent(productName + " 属于免税商品清单，可免税购买。");
        return clause;
    }

    private List<PolicyClauseInput> splitIntoClauses(String content) {
        String normalized = normalize(content);
        if (!StringUtils.hasText(normalized)) return List.of();

        List<PolicyClauseInput> clauses = splitByArticleBlocks(normalized);
        if (!clauses.isEmpty()) return clauses;

        clauses = splitByLineHeadings(normalized);
        if (!clauses.isEmpty()) return clauses;

        return splitByParagraph(normalized);
    }

    private List<PolicyClauseInput> splitByArticleBlocks(String content) {
        List<PolicyClauseInput> clauses = new ArrayList<>();
        Matcher matcher = ARTICLE_BLOCK_PATTERN.matcher(content);
        int idx = 1;
        while (matcher.find()) {
            String block = safeText(matcher.group(1));
            if (!StringUtils.hasText(block)) continue;
            String heading = extractArticleHeading(block, idx);
            clauses.add(buildClause(heading, block));
            idx++;
        }
        return clauses;
    }

    private List<PolicyClauseInput> splitByLineHeadings(String content) {
        List<PolicyClauseInput> clauses = new ArrayList<>();
        String[] lines = content.split("\\r?\\n");
        String heading = null;
        StringBuilder body = new StringBuilder();
        boolean seenHeading = false;
        int idx = 1;

        for (String line : lines) {
            String text = safeText(line);
            if (!StringUtils.hasText(text)) continue;

            Matcher matcher = LINE_HEADING_PATTERN.matcher(text);
            if (matcher.matches()) {
                seenHeading = true;
                if (body.length() > 0) {
                    clauses.add(buildClause(heading == null ? "Clause " + idx : heading, body.toString()));
                    idx++;
                    body.setLength(0);
                }
                heading = shortHeading(matcher.group(1), idx);
                body.append(text);
                continue;
            }
            if (body.length() > 0) body.append("\n");
            body.append(text);
        }
        if (body.length() > 0) {
            clauses.add(buildClause(heading == null ? "Clause " + idx : heading, body.toString()));
        }
        return seenHeading ? clauses : List.of();
    }

    private List<PolicyClauseInput> splitByParagraph(String content) {
        List<PolicyClauseInput> clauses = new ArrayList<>();
        if (!StringUtils.hasText(content)) return clauses;
        String[] parts = content.split("\\r?\\n\\s*\\r?\\n");
        int idx = 1;
        for (String part : parts) {
            String text = safeText(part);
            if (!StringUtils.hasText(text)) continue;
            PolicyClauseInput clause = new PolicyClauseInput();
            clause.setClause("Clause " + idx++);
            clause.setContent(text);
            clauses.add(clause);
        }
        if (clauses.isEmpty()) {
            clauses.add(buildClause("Clause 1", content));
        }
        return clauses;
    }

    private PolicyClauseInput buildClause(String clause, String content) {
        PolicyClauseInput item = new PolicyClauseInput();
        item.setClause(safeText(clause));
        item.setContent(safeText(content));
        return item;
    }

    private String extractArticleHeading(String block, int idx) {
        Matcher matcher = ARTICLE_TITLE_PATTERN.matcher(block);
        if (matcher.find()) return shortHeading(matcher.group(), idx);
        int lineEnd = block.indexOf('\n');
        String firstLine = lineEnd >= 0 ? block.substring(0, lineEnd) : block;
        return shortHeading(firstLine, idx);
    }

    private String shortHeading(String heading, int idx) {
        String text = safeText(heading);
        if (!StringUtils.hasText(text)) return "Clause " + idx;
        return text.length() <= 80 ? text : text.substring(0, 80);
    }

    private int addToVectorStore(String policyId, String policyName, String fileName, String policyDate, String sourceUrl,
                                 List<PolicyClauseInput> clauses, String docType, String attachmentName) {
        List<Document> vectors = new ArrayList<>();
        for (PolicyClauseInput clauseInput : clauses) {
            if (clauseInput == null || !StringUtils.hasText(clauseInput.getContent())) continue;
            String id = UUID.randomUUID().toString();
            String clause = StringUtils.hasText(clauseInput.getClause()) ? clauseInput.getClause() : "Unknown Clause";
            String content = clauseInput.getContent().trim();

            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("doc_id", id);
            metadata.put("policy_id", policyId);
            metadata.put("policy_name", policyName);
            metadata.put("file_name", fileName);
            metadata.put("policy_date", StringUtils.hasText(policyDate) ? policyDate : "");
            metadata.put("clause", clause);
            metadata.put("source_url", StringUtils.hasText(sourceUrl) ? sourceUrl : "");
            metadata.put("doc_type", docType);
            Integer articleNo = parseArticleNoFromClause(clause);
            if (articleNo != null) metadata.put("articleNo", articleNo);
            if (attachmentName != null) {
                metadata.put("attachment_name", attachmentName);
            }

            String vectorText = "Policy Name: " + policyName + "\nFile Name: " + fileName
                    + "\nPolicy Date: " + (policyDate != null ? policyDate : "")
                    + "\nClause: " + clause + "\nOriginal Text: " + content;
            vectors.add(new Document(id, vectorText, metadata));
        }
        if (!vectors.isEmpty()) {
            vectorStore.add(vectors);
        }
        return vectors.size();
    }

    private ByteArrayResource namedResource(byte[] bytes, String filename) {
        return new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    private String extension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) return "";
        return filename.substring(idx + 1).toLowerCase(Locale.ROOT);
    }

    private String baseName(String filename) {
        int idx = filename.lastIndexOf('.');
        return idx > 0 ? safeText(filename.substring(0, idx)) : safeText(filename);
    }

    private String buildDefaultPolicyId(String filename, String policyDate, String policyName) {
        String base = safeText(baseName(filename));
        if (!StringUtils.hasText(base)) base = safeText(policyName);
        String normalized = base.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\u4e00-\\u9fa5]+", "-");
        if (!StringUtils.hasText(normalized)) normalized = "policy";
        String datePart = StringUtils.hasText(policyDate) ? policyDate.trim() : "unknown-date";
        return "policy-" + normalized + "-" + datePart;
    }

    private String normalize(String content) {
        if (content == null) return "";
        String text = content.replace('\u00A0', ' ').replace('\u3000', ' ')
                .replace("\r\n", "\n").replace('\r', '\n');
        text = text.replaceAll("(?<!\\n)(第\\s*[" + CN_NUM + "]+\\s*条)", "\n$1");
        text = text.replaceAll("\\n{3,}", "\n\n");
        return safeText(text);
    }

    private String safeText(String text) {
        return text == null ? "" : text.trim();
    }

    /** 匹配「第X条」的正则，用于精确条款检索 */
    private static final Pattern QUERY_ARTICLE_PATTERN = Pattern.compile("第\\s*[" + CN_NUM + "]+\\s*条");

    @Override
    public List<Document> search(String query, int topK) {
        int fetchK = 50;
        Matcher m = QUERY_ARTICLE_PATTERN.matcher(query);
        Integer articleNo = null;
        if (m.find()) articleNo = parseArticleNoFromClause(m.group().trim());

        List<Document> raw;
        if (articleNo != null) {
            try {
                var req = SearchRequest.builder().query(query).topK(fetchK)
                        .filterExpression(new FilterExpressionBuilder().eq("articleNo", articleNo).build()).build();
                raw = vectorStore.similaritySearch(req);
                if (raw.isEmpty()) raw = vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(fetchK).build());
            } catch (Exception e) {
                raw = vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(fetchK).build());
            }
        } else {
            raw = vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(fetchK).build());
        }

        m = QUERY_ARTICLE_PATTERN.matcher(query);
        if (m.find()) {
            String articleRef = m.group().trim();
            String articleNorm = articleRef.replaceAll("\\s+", "");
            String articleDigit = toDigitArticleForm(articleNorm);
            String policyNameHint = query.substring(0, m.start()).trim();
            String policyNameNorm = policyNameHint.replaceAll("\\s+", "");

            List<Document> exactMatch = new ArrayList<>();
            List<Document> samePolicyOther = new ArrayList<>();
            List<Document> other = new ArrayList<>();
            for (Document doc : raw) {
                String clause = doc.getMetadata() != null ? String.valueOf(doc.getMetadata().get("clause")) : "";
                String policyName = doc.getMetadata() != null ? String.valueOf(doc.getMetadata().get("policy_name")) : "";
                String text = doc.getText() != null ? doc.getText() : "";
                String clauseNorm = clause.replaceAll("\\s+", "");
                String textNorm = text.replaceAll("\\s+", "");
                String policyNorm = policyName.replaceAll("\\s+", "");

                boolean clauseMatches = clauseNorm.contains(articleNorm) || textNorm.contains(articleNorm)
                        || (articleDigit != null && (clauseNorm.contains(articleDigit) || textNorm.contains(articleDigit)));
                boolean samePolicy = StringUtils.hasText(policyNameNorm) && policyNorm.contains(policyNameNorm);

                if (clauseMatches) {
                    exactMatch.add(doc);
                } else if (samePolicy) {
                    samePolicyOther.add(doc);
                } else {
                    other.add(doc);
                }
            }
            List<Document> merged = new ArrayList<>(exactMatch);
            merged.addAll(samePolicyOther);
            merged.addAll(other);
            return merged.stream().limit(topK).toList();
        }
        return raw.stream().limit(topK).toList();
    }

    /** 从条款文本解析「第X条」中的条号，支持 第四条->4, 第四十条->40, 第4条->4 */
    private Integer parseArticleNoFromClause(String clause) {
        if (clause == null || clause.length() < 2) return null;
        String inner = clause.replace("第", "").replace("条", "").replaceAll("\\s+", "");
        if (inner.isEmpty()) return null;
        if (inner.matches("\\d+")) {
            int n = Integer.parseInt(inner);
            return n > 0 && n <= 1000 ? n : null;
        }
        int idx = inner.indexOf('十');
        if (idx >= 0) {
            int tens = idx > 0 ? cnDigit(inner.substring(0, idx)) : 1;
            int ones = idx < inner.length() - 1 ? cnDigit(inner.substring(idx + 1)) : 0;
            if (tens < 0) tens = 1;
            int n = tens * 10 + (ones >= 0 ? ones : 0);
            return n > 0 && n <= 1000 ? n : null;
        }
        int n = cnDigit(inner);
        return n > 0 && n <= 1000 ? n : null;
    }

    private int cnDigit(String s) {
        if (s == null || s.isEmpty()) return -1;
        return switch (s) {
            case "一" -> 1; case "二", "两" -> 2; case "三" -> 3; case "四" -> 4; case "五" -> 5;
            case "六" -> 6; case "七" -> 7; case "八" -> 8; case "九" -> 9; case "零", "〇" -> 0;
            default -> s.matches("\\d+") ? Integer.parseInt(s) : -1;
        };
    }

    /** 将「第四条」转为「第4条」便于与阿拉伯数字条款匹配 */
    private String toDigitArticleForm(String articleNorm) {
        if (articleNorm == null || articleNorm.length() < 2) return null;
        String inner = articleNorm.replace("第", "").replace("条", "").replaceAll("\\s+", "");
        if (inner.isEmpty()) return null;
        StringBuilder sb = new StringBuilder("第");
        for (int i = 0; i < inner.length(); i++) {
            char c = inner.charAt(i);
            if (c >= '0' && c <= '9') sb.append(c);
            else if (c == '\u5341') sb.append("10");  // 十
            else if (c == '\u767e') sb.append("100");  // 百
            else {
                int d = -1;
                if (c == '一') d = 1; else if (c == '二' || c == '两') d = 2; else if (c == '三') d = 3;
                else if (c == '四') d = 4; else if (c == '五') d = 5; else if (c == '六') d = 6;
                else if (c == '七') d = 7; else if (c == '八') d = 8; else if (c == '九') d = 9; else if (c == '零' || c == '〇') d = 0;
                if (d >= 0) sb.append(d);
                else sb.append(c);
            }
        }
        sb.append("条");
        return sb.toString();
    }
}
