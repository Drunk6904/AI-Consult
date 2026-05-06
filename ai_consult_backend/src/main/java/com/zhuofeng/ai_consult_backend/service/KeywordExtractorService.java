package com.zhuofeng.ai_consult_backend.service;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class KeywordExtractorService {

    private static final Set<String> STOP_WORDS = Set.of(
            "的", "了", "是", "在", "我", "有", "和", "就", "不", "人", "都", "一", "一个",
            "上", "也", "很", "到", "说", "要", "去", "你", "会", "着", "没有", "看", "好",
            "自己", "这", "那", "什么", "怎么", "如何", "为什么", "哪", "哪里", "哪个",
            "吗", "呢", "啊", "吧", "呀", "哦", "嗯", "哈", "请问", "麻烦", "想", "能",
            "可以", "应该", "需要", "知道", "了解", "一下", "帮", "帮忙", "帮助");

    private static final Map<String, String> KEYWORD_CATEGORIES = Map.ofEntries(
            Map.entry("价格", "价格咨询"),
            Map.entry("多少钱", "价格咨询"),
            Map.entry("收费", "价格咨询"),
            Map.entry("费用", "价格咨询"),
            Map.entry("付费", "价格咨询"),
            Map.entry("免费", "价格咨询"),
            Map.entry("退款", "退款问题"),
            Map.entry("退货", "退款问题"),
            Map.entry("退钱", "退款问题"),
            Map.entry("退费", "退款问题"),
            Map.entry("发货", "物流配送"),
            Map.entry("物流", "物流配送"),
            Map.entry("快递", "物流配送"),
            Map.entry("配送", "物流配送"),
            Map.entry("收货", "物流配送"),
            Map.entry("订单", "订单问题"),
            Map.entry("下单", "订单问题"),
            Map.entry("购买", "订单问题"),
            Map.entry("支付", "支付问题"),
            Map.entry("付款", "支付问题"),
            Map.entry("银行卡", "支付问题"),
            Map.entry("微信支付", "支付问题"),
            Map.entry("支付宝", "支付问题"),
            Map.entry("账号", "账号问题"),
            Map.entry("登录", "账号问题"),
            Map.entry("注册", "账号问题"),
            Map.entry("密码", "账号问题"),
            Map.entry("修改", "修改信息"),
            Map.entry("更改", "修改信息"),
            Map.entry("更换", "修改信息"),
            Map.entry("取消", "取消操作"),
            Map.entry("投诉", "投诉建议"),
            Map.entry("建议", "投诉建议"),
            Map.entry("意见", "投诉建议"),
            Map.entry("功能", "功能咨询"),
            Map.entry("使用", "功能咨询"),
            Map.entry("操作", "功能咨询"),
            Map.entry("怎么用", "功能咨询"),
            Map.entry("会员", "会员服务"),
            Map.entry("VIP", "会员服务"),
            Map.entry("优惠", "优惠活动"),
            Map.entry("折扣", "优惠活动"),
            Map.entry("活动", "优惠活动"),
            Map.entry("促销", "优惠活动"),
            Map.entry("客服", "客服咨询"),
            Map.entry("人工", "客服咨询"),
            Map.entry("联系", "客服咨询"));

    public List<String> extractKeywords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<String> keywords = new ArrayList<>();
        String cleanText = text.toLowerCase().trim();

        for (Map.Entry<String, String> entry : KEYWORD_CATEGORIES.entrySet()) {
            if (cleanText.contains(entry.getKey())) {
                if (!keywords.contains(entry.getValue())) {
                    keywords.add(entry.getValue());
                }
            }
        }

        String[] words = text.split("[\\s,，。！？、；：\"''（）【】《》]+");
        for (String word : words) {
            word = word.trim();
            if (word.length() >= 2 && !STOP_WORDS.contains(word) && !keywords.contains(word)) {
                if (isMeaningfulWord(word)) {
                    keywords.add(word);
                }
            }
        }

        return keywords.size() > 5 ? keywords.subList(0, 5) : keywords;
    }

    public String categorizeQuestion(String question) {
        if (question == null || question.trim().isEmpty()) {
            return "其他问题";
        }

        String lowerQuestion = question.toLowerCase();

        for (Map.Entry<String, String> entry : KEYWORD_CATEGORIES.entrySet()) {
            if (lowerQuestion.contains(entry.getKey())) {
                return entry.getValue();
            }
        }

        return "其他问题";
    }

    public double calculateSimilarity(String text1, String text2) {
        if (text1 == null || text2 == null) {
            return 0.0;
        }

        Set<String> words1 = extractWordSet(text1);
        Set<String> words2 = extractWordSet(text2);

        if (words1.isEmpty() || words2.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(words1);
        intersection.retainAll(words2);

        Set<String> union = new HashSet<>(words1);
        union.addAll(words2);

        return (double) intersection.size() / union.size();
    }

    private Set<String> extractWordSet(String text) {
        Set<String> words = new HashSet<>();
        String[] tokens = text.toLowerCase().split("[\\s,，。！？、；：\"''（）【】《》]+");
        for (String token : tokens) {
            token = token.trim();
            if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
                words.add(token);
            }
        }
        return words;
    }

    private boolean isMeaningfulWord(String word) {
        if (word.matches("[0-9]+")) {
            return false;
        }
        if (word.matches("[a-zA-Z]{1,2}")) {
            return false;
        }
        return true;
    }

    public String normalizeQuestion(String question) {
        if (question == null) {
            return "";
        }

        String normalized = question.toLowerCase().trim();
        normalized = normalized.replaceAll("[？?！!。，,、；;：:]", " ");
        normalized = normalized.replaceAll("\\s+", " ").trim();

        return normalized;
    }
}
