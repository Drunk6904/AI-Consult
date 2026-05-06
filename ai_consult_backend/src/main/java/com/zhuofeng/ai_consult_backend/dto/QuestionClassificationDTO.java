package com.zhuofeng.ai_consult_backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class QuestionClassificationDTO {
    
    @JsonProperty("primary_category")
    private String primaryCategory;
    
    @JsonProperty("secondary_category")
    private String secondaryCategory;
    
    @JsonProperty("urgency")
    private String urgency;
    
    @JsonProperty("sentiment")
    private String sentiment;
    
    @JsonProperty("confidence")
    private Double confidence;
    
    @JsonProperty("keywords")
    private String keywords;
    
    @JsonProperty("suggested_action")
    private String suggestedAction;
    
    public QuestionClassificationDTO() {}
    
    public QuestionClassificationDTO(String primaryCategory, String secondaryCategory, 
                                     String urgency, String sentiment, Double confidence,
                                     String keywords, String suggestedAction) {
        this.primaryCategory = primaryCategory;
        this.secondaryCategory = secondaryCategory;
        this.urgency = urgency;
        this.sentiment = sentiment;
        this.confidence = confidence;
        this.keywords = keywords;
        this.suggestedAction = suggestedAction;
    }
    
    public String getPrimaryCategory() {
        return primaryCategory;
    }
    
    public void setPrimaryCategory(String primaryCategory) {
        this.primaryCategory = primaryCategory;
    }
    
    public String getSecondaryCategory() {
        return secondaryCategory;
    }
    
    public void setSecondaryCategory(String secondaryCategory) {
        this.secondaryCategory = secondaryCategory;
    }
    
    public String getUrgency() {
        return urgency;
    }
    
    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }
    
    public String getSentiment() {
        return sentiment;
    }
    
    public void setSentiment(String sentiment) {
        this.sentiment = sentiment;
    }
    
    public Double getConfidence() {
        return confidence;
    }
    
    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }
    
    public String getKeywords() {
        return keywords;
    }
    
    public void setKeywords(String keywords) {
        this.keywords = keywords;
    }
    
    public String getSuggestedAction() {
        return suggestedAction;
    }
    
    public void setSuggestedAction(String suggestedAction) {
        this.suggestedAction = suggestedAction;
    }
    
    public String getFullCategory() {
        if (secondaryCategory != null && !secondaryCategory.isEmpty()) {
            return primaryCategory + " - " + secondaryCategory;
        }
        return primaryCategory;
    }
    
    public String getMethod() {
        return "AI";
    }
}
