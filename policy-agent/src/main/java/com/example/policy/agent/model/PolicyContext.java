package com.example.policy.agent.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Graph 状态上下文
 * 字段: question, policyQuestion, matchedPolicies, policyOriginalText, analysis, interpretationDraft, finalReport, workflow
 */
public class PolicyContext {

    private String question;
    private boolean policyQuestion;
    private List<Object> matchedPolicies = new ArrayList<>();
    private String policyOriginalText;
    private String analysis;
    private String interpretationDraft;
    private String finalReport;
    private List<String> workflow = new ArrayList<>();

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public boolean isPolicyQuestion() { return policyQuestion; }
    public void setPolicyQuestion(boolean policyQuestion) { this.policyQuestion = policyQuestion; }
    public List<Object> getMatchedPolicies() { return matchedPolicies; }
    public void setMatchedPolicies(List<Object> matchedPolicies) { this.matchedPolicies = matchedPolicies; }
    public String getPolicyOriginalText() { return policyOriginalText; }
    public void setPolicyOriginalText(String policyOriginalText) { this.policyOriginalText = policyOriginalText; }
    public String getAnalysis() { return analysis; }
    public void setAnalysis(String analysis) { this.analysis = analysis; }
    public String getInterpretationDraft() { return interpretationDraft; }
    public void setInterpretationDraft(String interpretationDraft) { this.interpretationDraft = interpretationDraft; }
    public String getFinalReport() { return finalReport; }
    public void setFinalReport(String finalReport) { this.finalReport = finalReport; }
    public List<String> getWorkflow() { return workflow; }
    public void setWorkflow(List<String> workflow) { this.workflow = workflow; }
}
