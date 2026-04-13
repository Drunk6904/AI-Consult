package com.zhuofeng.ai_consult_backend.dto;

public class LLMConfigDTO {
    private String llmProvider;
    private Integer llmParallelCount;
    private String ollamaBaseUrl;
    private String ollamaModel;
    private String openaiApiKey;
    private String openaiBaseUrl;
    private String openaiModel;
    private Integer chunkerOutlineSize;
    private Integer chunkerOutlineOverlap;
    private Integer chunkerContentSize;
    private Integer chunkerContentOverlap;

    public LLMConfigDTO() {}

    public LLMConfigDTO(String llmProvider, Integer llmParallelCount, String ollamaBaseUrl, String ollamaModel,
                        String openaiApiKey, String openaiBaseUrl, String openaiModel,
                        Integer chunkerOutlineSize, Integer chunkerOutlineOverlap,
                        Integer chunkerContentSize, Integer chunkerContentOverlap) {
        this.llmProvider = llmProvider;
        this.llmParallelCount = llmParallelCount;
        this.ollamaBaseUrl = ollamaBaseUrl;
        this.ollamaModel = ollamaModel;
        this.openaiApiKey = openaiApiKey;
        this.openaiBaseUrl = openaiBaseUrl;
        this.openaiModel = openaiModel;
        this.chunkerOutlineSize = chunkerOutlineSize;
        this.chunkerOutlineOverlap = chunkerOutlineOverlap;
        this.chunkerContentSize = chunkerContentSize;
        this.chunkerContentOverlap = chunkerContentOverlap;
    }

    public String getLlmProvider() {
        return llmProvider;
    }

    public void setLlmProvider(String llmProvider) {
        this.llmProvider = llmProvider;
    }

    public Integer getLlmParallelCount() {
        return llmParallelCount;
    }

    public void setLlmParallelCount(Integer llmParallelCount) {
        this.llmParallelCount = llmParallelCount;
    }

    public String getOllamaBaseUrl() {
        return ollamaBaseUrl;
    }

    public void setOllamaBaseUrl(String ollamaBaseUrl) {
        this.ollamaBaseUrl = ollamaBaseUrl;
    }

    public String getOllamaModel() {
        return ollamaModel;
    }

    public void setOllamaModel(String ollamaModel) {
        this.ollamaModel = ollamaModel;
    }

    public String getOpenaiApiKey() {
        return openaiApiKey;
    }

    public void setOpenaiApiKey(String openaiApiKey) {
        this.openaiApiKey = openaiApiKey;
    }

    public String getOpenaiBaseUrl() {
        return openaiBaseUrl;
    }

    public void setOpenaiBaseUrl(String openaiBaseUrl) {
        this.openaiBaseUrl = openaiBaseUrl;
    }

    public String getOpenaiModel() {
        return openaiModel;
    }

    public void setOpenaiModel(String openaiModel) {
        this.openaiModel = openaiModel;
    }

    public Integer getChunkerOutlineSize() {
        return chunkerOutlineSize;
    }

    public void setChunkerOutlineSize(Integer chunkerOutlineSize) {
        this.chunkerOutlineSize = chunkerOutlineSize;
    }

    public Integer getChunkerOutlineOverlap() {
        return chunkerOutlineOverlap;
    }

    public void setChunkerOutlineOverlap(Integer chunkerOutlineOverlap) {
        this.chunkerOutlineOverlap = chunkerOutlineOverlap;
    }

    public Integer getChunkerContentSize() {
        return chunkerContentSize;
    }

    public void setChunkerContentSize(Integer chunkerContentSize) {
        this.chunkerContentSize = chunkerContentSize;
    }

    public Integer getChunkerContentOverlap() {
        return chunkerContentOverlap;
    }

    public void setChunkerContentOverlap(Integer chunkerContentOverlap) {
        this.chunkerContentOverlap = chunkerContentOverlap;
    }
}
