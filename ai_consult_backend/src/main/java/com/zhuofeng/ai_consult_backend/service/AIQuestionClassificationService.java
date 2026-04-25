package com.zhuofeng.ai_consult_backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhuofeng.ai_consult_backend.dto.QuestionClassificationDTO;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClient;
import com.zhuofeng.ai_consult_backend.service.llm.LLMClientFactory;
import com.zhuofeng.ai_consult_backend.service.prompt.PromptLoaderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AIQuestionClassificationService {
    
    private static final Logger log = LoggerFactory.getLogger(AIQuestionClassificationService.class);
    
    private static final String CLASSIFICATION_PROMPT_NAME = "question_classification";
    private static final String QUESTION_PLACEHOLDER = "{{QUESTION_PLACEHOLDER}}";
    
    @Autowired
    private ObjectMapper objectMapper;
    
    @Autowired
    private LLMClientFactory llmClientFactory;
    
    @Autowired
    private PromptLoaderService promptLoaderService;
    
    private final Map<String, QuestionClassificationDTO> classificationCache = new ConcurrentHashMap<>();
    
    private static final Map<String, QuestionClassificationDTO> CATEGORY_RULES = new LinkedHashMap<>();
    
    static {
        CATEGORY_RULES.put("支付失败|付款|无法支付|扣款", 
                new QuestionClassificationDTO("支付问题", "支付失败", "高", "负面", 0.8, "支付,付款", "转人工"));
        CATEGORY_RULES.put("退款|退钱|退货|退费", 
                new QuestionClassificationDTO("支付问题", "退款申请", "高", "负面", 0.8, "退款", "转人工"));
        CATEGORY_RULES.put("登录失败|无法登录|账号被锁|密码错误", 
                new QuestionClassificationDTO("账号问题", "登录问题", "高", "负面", 0.8, "登录,账号", "转人工"));
        CATEGORY_RULES.put("注册|创建账号|新账号", 
                new QuestionClassificationDTO("账号问题", "注册问题", "中", "中性", 0.7, "注册", "自动回复"));
        CATEGORY_RULES.put("订单|下单|购买|订单号", 
                new QuestionClassificationDTO("订单问题", "订单查询", "中", "中性", 0.7, "订单", "查询系统"));
        CATEGORY_RULES.put("发货|物流|快递|配送|收货", 
                new QuestionClassificationDTO("物流配送", "物流查询", "中", "中性", 0.7, "物流,发货", "查询系统"));
        CATEGORY_RULES.put("投诉|不满|差评|愤怒", 
                new QuestionClassificationDTO("投诉建议", "用户投诉", "高", "负面", 0.9, "投诉", "转人工"));
        CATEGORY_RULES.put("建议|意见|反馈", 
                new QuestionClassificationDTO("投诉建议", "意见反馈", "低", "正面", 0.7, "建议", "记录反馈"));
        CATEGORY_RULES.put("价格|多少钱|收费|费用|付费", 
                new QuestionClassificationDTO("产品咨询", "价格咨询", "低", "中性", 0.7, "价格,费用", "自动回复"));
        CATEGORY_RULES.put("功能|特性|有什么用|能做什么", 
                new QuestionClassificationDTO("产品咨询", "功能咨询", "低", "中性", 0.7, "功能", "提供文档"));
        CATEGORY_RULES.put("怎么用|如何使用|操作步骤|使用方法", 
                new QuestionClassificationDTO("功能使用", "使用指导", "低", "中性", 0.7, "使用方法", "提供文档"));
        CATEGORY_RULES.put("API|接口|调用|代码|技术|开发", 
                new QuestionClassificationDTO("技术支持", "API问题", "中", "中性", 0.8, "API,技术", "提供文档"));
        CATEGORY_RULES.put("错误|bug|问题|故障|异常", 
                new QuestionClassificationDTO("技术支持", "故障排查", "高", "负面", 0.8, "错误,故障", "转人工"));
        CATEGORY_RULES.put("会员|VIP|权限|特权", 
                new QuestionClassificationDTO("账号问题", "会员服务", "中", "中性", 0.7, "会员", "自动回复"));
        CATEGORY_RULES.put("优惠|折扣|活动|促销", 
                new QuestionClassificationDTO("产品咨询", "优惠活动", "低", "正面", 0.7, "优惠", "自动回复"));
    }
    
    public QuestionClassificationDTO classifyQuestion(String question) {
        if (question == null || question.trim().isEmpty()) {
            return getDefaultClassification();
        }
        
        String cacheKey = question.trim().toLowerCase();
        if (classificationCache.containsKey(cacheKey)) {
            return classificationCache.get(cacheKey);
        }
        
        QuestionClassificationDTO classification = classifyByAI(question);
        
        if (classification == null) {
            classification = classifyByRules(question);
        }
        
        classificationCache.put(cacheKey, classification);
        
        if (classificationCache.size() > 1000) {
            classificationCache.clear();
        }
        
        return classification;
    }
    
    private QuestionClassificationDTO classifyByAI(String question) {
        try {
            String systemPrompt = promptLoaderService.getPrompt(CLASSIFICATION_PROMPT_NAME);
            if (systemPrompt == null) {
                log.warn("无法加载提示词：{}，使用规则分类", CLASSIFICATION_PROMPT_NAME);
                return null;
            }
            
            systemPrompt = systemPrompt.replace(QUESTION_PLACEHOLDER, question);
            
            LLMClient llmClient = llmClientFactory.getCurrentLLMClient();
            
            String aiResponse = llmClient.chat(question, systemPrompt).block();
            
            if (aiResponse != null && !aiResponse.isEmpty()) {
                QuestionClassificationDTO classification = parseClassificationFromText(aiResponse);
                if (classification != null && classification.getPrimaryCategory() != null) {
                    log.info("AI分类成功：{} - {}", classification.getPrimaryCategory(), classification.getSecondaryCategory());
                    return classification;
                }
            }
        } catch (Exception e) {
            log.warn("AI分类失败，使用规则分类: {}", e.getMessage());
        }
        return null;
    }
    
    private QuestionClassificationDTO parseClassificationFromText(String text) {
        try {
            String jsonStr = extractJsonFromMarkdown(text);
            
            Map<String, Object> map = objectMapper.readValue(jsonStr, new TypeReference<Map<String, Object>>() {});
            
            return new QuestionClassificationDTO(
                    getStringValue(map, "primary_category", "其他问题"),
                    getStringValue(map, "secondary_category", "未分类"),
                    getStringValue(map, "urgency", "低"),
                    getStringValue(map, "sentiment", "中性"),
                    getDoubleValue(map, "confidence", 0.5),
                    getStringValue(map, "keywords", ""),
                    getStringValue(map, "suggested_action", "人工审核")
            );
        } catch (Exception e) {
            log.warn("解析AI分类结果失败: {}", e.getMessage());
            return null;
        }
    }
    
    private String extractJsonFromMarkdown(String content) {
        if (content == null || content.isEmpty()) {
            return content;
        }
        
        int jsonStart = content.indexOf("```json");
        if (jsonStart == -1) {
            jsonStart = content.indexOf("```");
        }
        
        if (jsonStart != -1) {
            int jsonEnd = content.indexOf("```", jsonStart + 3);
            if (jsonEnd != -1) {
                String jsonContent = content.substring(jsonStart, jsonEnd + 3);
                jsonContent = jsonContent.replaceAll("```json\\s*", "").replaceAll("```\\s*", "");
                return jsonContent.trim();
            }
        }
        
        int braceStart = content.indexOf('{');
        int braceEnd = content.lastIndexOf('}');
        if (braceStart >= 0 && braceEnd > braceStart) {
            return content.substring(braceStart, braceEnd + 1);
        }
        
        return content;
    }
    
    private String getStringValue(Map<String, Object> map, String key, String defaultValue) {
        Object value = map.get(key);
        return value != null ? value.toString() : defaultValue;
    }
    
    private Double getDoubleValue(Map<String, Object> map, String key, Double defaultValue) {
        Object value = map.get(key);
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            } catch (NumberFormatException e) {
                return defaultValue;
            }
        }
        return defaultValue;
    }
    
    private QuestionClassificationDTO classifyByRules(String question) {
        String lowerQuestion = question.toLowerCase();
        
        for (Map.Entry<String, QuestionClassificationDTO> entry : CATEGORY_RULES.entrySet()) {
            String[] keywords = entry.getKey().split("\\|");
            for (String keyword : keywords) {
                if (lowerQuestion.contains(keyword)) {
                    QuestionClassificationDTO template = entry.getValue();
                    return new QuestionClassificationDTO(
                            template.getPrimaryCategory(),
                            template.getSecondaryCategory(),
                            template.getUrgency(),
                            template.getSentiment(),
                            template.getConfidence(),
                            template.getKeywords(),
                            template.getSuggestedAction()
                    );
                }
            }
        }
        
        return getDefaultClassification();
    }
    
    private QuestionClassificationDTO getDefaultClassification() {
        return new QuestionClassificationDTO(
                "其他问题",
                "未分类",
                "低",
                "中性",
                0.5,
                "",
                "人工审核"
        );
    }
    
    public void clearCache() {
        classificationCache.clear();
    }
    
    public int getCacheSize() {
        return classificationCache.size();
    }
}
