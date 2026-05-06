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
import java.util.concurrent.atomic.AtomicInteger;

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
    private final Map<String, String> normalizedQuestionCache = new ConcurrentHashMap<>();
    
    private final AtomicInteger ruleClassifiedCount = new AtomicInteger(0);
    private final AtomicInteger similarityClassifiedCount = new AtomicInteger(0);
    private final AtomicInteger aiClassifiedCount = new AtomicInteger(0);
    private final AtomicInteger totalClassifiedCount = new AtomicInteger(0);
    
    private static final Map<String, QuestionClassificationDTO> CATEGORY_RULES = new LinkedHashMap<>();
    
    static {
        CATEGORY_RULES.put("支付失败|付款失败|无法支付|扣款|支付不了|付不了款", 
                new QuestionClassificationDTO("支付问题", "支付失败", "高", "负面", 0.95, "支付,付款", "转人工"));
        CATEGORY_RULES.put("退款|退钱|退货|退费|申请退款|怎么退款", 
                new QuestionClassificationDTO("支付问题", "退款申请", "高", "负面", 0.95, "退款", "转人工"));
        CATEGORY_RULES.put("登录失败|无法登录|账号被锁|密码错误|登不上|登录不了", 
                new QuestionClassificationDTO("账号问题", "登录问题", "高", "负面", 0.95, "登录,账号", "转人工"));
        CATEGORY_RULES.put("注册|创建账号|新账号|怎么注册|注册不了", 
                new QuestionClassificationDTO("账号问题", "注册问题", "中", "中性", 0.9, "注册", "自动回复"));
        CATEGORY_RULES.put("订单|下单|购买|订单号|查订单|我的订单|订单查询", 
                new QuestionClassificationDTO("订单问题", "订单查询", "中", "中性", 0.9, "订单", "查询系统"));
        CATEGORY_RULES.put("发货|物流|快递|配送|收货|什么时候发货|物流查询|快递查询", 
                new QuestionClassificationDTO("物流配送", "物流查询", "中", "中性", 0.9, "物流,发货", "查询系统"));
        CATEGORY_RULES.put("投诉|不满|差评|愤怒|生气|要投诉|投诉你们", 
                new QuestionClassificationDTO("投诉建议", "用户投诉", "高", "负面", 0.95, "投诉", "转人工"));
        CATEGORY_RULES.put("建议|意见|反馈|提建议|我的建议", 
                new QuestionClassificationDTO("投诉建议", "意见反馈", "低", "正面", 0.85, "建议", "记录反馈"));
        CATEGORY_RULES.put("价格|多少钱|收费|费用|付费|怎么收费|收费标准", 
                new QuestionClassificationDTO("产品咨询", "价格咨询", "低", "中性", 0.9, "价格,费用", "自动回复"));
        CATEGORY_RULES.put("功能|特性|有什么用|能做什么|有什么功能", 
                new QuestionClassificationDTO("产品咨询", "功能咨询", "低", "中性", 0.85, "功能", "提供文档"));
        CATEGORY_RULES.put("怎么用|如何使用|操作步骤|使用方法|怎么操作|使用教程", 
                new QuestionClassificationDTO("功能使用", "使用指导", "低", "中性", 0.85, "使用方法", "提供文档"));
        CATEGORY_RULES.put("API|接口|调用|代码|技术|开发|SDK", 
                new QuestionClassificationDTO("技术支持", "API问题", "中", "中性", 0.9, "API,技术", "提供文档"));
        CATEGORY_RULES.put("错误|bug|问题|故障|异常|报错|出错了|系统错误", 
                new QuestionClassificationDTO("技术支持", "故障排查", "高", "负面", 0.85, "错误,故障", "转人工"));
        CATEGORY_RULES.put("会员|VIP|权限|特权|开通会员|会员权益", 
                new QuestionClassificationDTO("账号问题", "会员服务", "中", "中性", 0.9, "会员", "自动回复"));
        CATEGORY_RULES.put("优惠|折扣|活动|促销|优惠券|有优惠吗", 
                new QuestionClassificationDTO("产品咨询", "优惠活动", "低", "正面", 0.9, "优惠", "自动回复"));
        CATEGORY_RULES.put("客服|人工|转人工|人工客服|找客服", 
                new QuestionClassificationDTO("服务请求", "转人工", "高", "中性", 0.95, "客服", "转人工"));
        CATEGORY_RULES.put("你好|您好|在吗|hello|hi", 
                new QuestionClassificationDTO("问候", "打招呼", "低", "正面", 0.95, "问候", "自动回复"));
        CATEGORY_RULES.put("谢谢|感谢|thanks|thank", 
                new QuestionClassificationDTO("问候", "感谢", "低", "正面", 0.95, "感谢", "自动回复"));
        CATEGORY_RULES.put("再见|拜拜|bye", 
                new QuestionClassificationDTO("问候", "告别", "低", "正面", 0.95, "告别", "结束会话"));
        CATEGORY_RULES.put("修改|更改|更新|编辑", 
                new QuestionClassificationDTO("账号问题", "信息修改", "中", "中性", 0.8, "修改", "自动回复"));
        CATEGORY_RULES.put("取消|撤销|关闭", 
                new QuestionClassificationDTO("订单问题", "取消操作", "中", "中性", 0.8, "取消", "查询系统"));
        CATEGORY_RULES.put("时间|什么时候|多久|几点", 
                new QuestionClassificationDTO("咨询类", "时间咨询", "低", "中性", 0.75, "时间", "自动回复"));
        CATEGORY_RULES.put("地址|在哪里|位置|地点", 
                new QuestionClassificationDTO("咨询类", "地址咨询", "低", "中性", 0.75, "地址", "自动回复"));
        CATEGORY_RULES.put("联系方式|电话|邮箱|联系客服", 
                new QuestionClassificationDTO("咨询类", "联系方式", "低", "中性", 0.8, "联系方式", "自动回复"));
    }
    
    public QuestionClassificationDTO classifyQuestion(String question) {
        if (question == null || question.trim().isEmpty()) {
            return getDefaultClassification();
        }
        
        totalClassifiedCount.incrementAndGet();
        String cacheKey = question.trim().toLowerCase();
        
        if (classificationCache.containsKey(cacheKey)) {
            return classificationCache.get(cacheKey);
        }
        
        QuestionClassificationDTO result = classifyByRules(question);
        if (result != null) {
            ruleClassifiedCount.incrementAndGet();
            classificationCache.put(cacheKey, result);
            return result;
        }
        
        result = classifyBySimilarity(question);
        if (result != null) {
            similarityClassifiedCount.incrementAndGet();
            classificationCache.put(cacheKey, result);
            return result;
        }
        
        result = classifyByAI(question);
        if (result != null) {
            aiClassifiedCount.incrementAndGet();
            classificationCache.put(cacheKey, result);
            normalizedQuestionCache.put(normalizeQuestion(question), cacheKey);
            return result;
        }
        
        result = getDefaultClassification();
        classificationCache.put(cacheKey, result);
        return result;
    }
    
    private QuestionClassificationDTO classifyByRules(String question) {
        String lowerQuestion = question.toLowerCase();
        
        for (Map.Entry<String, QuestionClassificationDTO> entry : CATEGORY_RULES.entrySet()) {
            String[] keywords = entry.getKey().split("\\|");
            for (String keyword : keywords) {
                if (lowerQuestion.contains(keyword.toLowerCase())) {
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
        
        return null;
    }
    
    private QuestionClassificationDTO classifyBySimilarity(String question) {
        if (normalizedQuestionCache.isEmpty()) {
            return null;
        }
        
        String normalized = normalizeQuestion(question);
        double bestSimilarity = 0;
        String bestMatchKey = null;
        
        for (Map.Entry<String, String> entry : normalizedQuestionCache.entrySet()) {
            double similarity = calculateJaccardSimilarity(normalized, entry.getKey());
            if (similarity > bestSimilarity && similarity >= 0.6) {
                bestSimilarity = similarity;
                bestMatchKey = entry.getValue();
            }
        }
        
        if (bestMatchKey != null) {
            QuestionClassificationDTO cached = classificationCache.get(bestMatchKey);
            if (cached != null) {
                return new QuestionClassificationDTO(
                        cached.getPrimaryCategory(),
                        cached.getSecondaryCategory(),
                        cached.getUrgency(),
                        cached.getSentiment(),
                        cached.getConfidence() * bestSimilarity,
                        cached.getKeywords(),
                        cached.getSuggestedAction()
                );
            }
        }
        
        return null;
    }
    
    private String normalizeQuestion(String question) {
        return question.toLowerCase()
                .replaceAll("[？?！!。，,、\\s]+", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
    
    private double calculateJaccardSimilarity(String s1, String s2) {
        Set<String> set1 = new HashSet<>(Arrays.asList(s1.split("")));
        Set<String> set2 = new HashSet<>(Arrays.asList(s2.split("")));
        
        if (set1.isEmpty() && set2.isEmpty()) return 1.0;
        if (set1.isEmpty() || set2.isEmpty()) return 0.0;
        
        Set<String> intersection = new HashSet<>(set1);
        intersection.retainAll(set2);
        
        Set<String> union = new HashSet<>(set1);
        union.addAll(set2);
        
        return (double) intersection.size() / union.size();
    }
    
    private QuestionClassificationDTO classifyByAI(String question) {
        try {
            String systemPrompt = promptLoaderService.getPrompt(CLASSIFICATION_PROMPT_NAME);
            if (systemPrompt == null) {
                log.warn("无法加载提示词：{}，跳过AI分类", CLASSIFICATION_PROMPT_NAME);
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
            log.warn("AI分类失败: {}", e.getMessage());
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
        normalizedQuestionCache.clear();
    }
    
    public int getCacheSize() {
        return classificationCache.size();
    }
    
    public Map<String, Integer> getStatistics() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("total", totalClassifiedCount.get());
        stats.put("ruleClassified", ruleClassifiedCount.get());
        stats.put("similarityClassified", similarityClassifiedCount.get());
        stats.put("aiClassified", aiClassifiedCount.get());
        stats.put("cacheSize", classificationCache.size());
        
        int total = totalClassifiedCount.get();
        if (total > 0) {
            stats.put("rulePercentage", (int) (ruleClassifiedCount.get() * 100.0 / total));
            stats.put("similarityPercentage", (int) (similarityClassifiedCount.get() * 100.0 / total));
            stats.put("aiPercentage", (int) (aiClassifiedCount.get() * 100.0 / total));
        }
        
        return stats;
    }
    
    public void resetStatistics() {
        ruleClassifiedCount.set(0);
        similarityClassifiedCount.set(0);
        aiClassifiedCount.set(0);
        totalClassifiedCount.set(0);
    }
}
