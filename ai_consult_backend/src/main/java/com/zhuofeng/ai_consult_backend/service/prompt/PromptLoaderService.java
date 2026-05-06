package com.zhuofeng.ai_consult_backend.service.prompt;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 提示词加载服务
 * 支持从 classpath:prompts/ 目录加载提示词文件
 * 提供缓存和热重载功能
 */
@Slf4j
@Service
public class PromptLoaderService {

    /**
     * 提示词缓存
     */
    private final ConcurrentHashMap<String, String> promptCache = new ConcurrentHashMap<>();

    /**
     * 提示词基础路径
     */
    @Value("${prompt.base-path:classpath:prompts/}")
    private String promptBasePath;

    /**
     * 是否启用缓存
     */
    @Value("${prompt.cache.enabled:true}")
    private boolean cacheEnabled;

    /**
     * 提示词文件扩展名
     */
    @Value("${prompt.file-extension:.txt}")
    private String fileExtension;

    /**
     * 初始化时预加载所有提示词
     */
    @PostConstruct
    public void init() {
        log.info("初始化提示词加载服务，基础路径：{}, 缓存启用：{}", promptBasePath, cacheEnabled);
        try {
            preloadAllPrompts();
        } catch (IOException e) {
            log.error("预加载提示词失败", e);
        }
    }

    /**
     * 预加载所有提示词文件
     */
    private void preloadAllPrompts() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        String pattern = promptBasePath + "*" + fileExtension;
        
        log.info("扫描提示词文件：{}", pattern);
        Resource[] resources = resolver.getResources(pattern);
        
        for (Resource resource : resources) {
            String filename = getFilenameFromResource(resource);
            if (filename != null) {
                String promptKey = filename.replace(fileExtension, "");
                String content = loadPromptFromFile(resource);
                if (content != null) {
                    promptCache.put(promptKey, content);
                    log.info("已加载提示词：{} ({} 字符)", promptKey, content.length());
                }
            }
        }
        
        log.info("提示词预加载完成，共加载 {} 个提示词", promptCache.size());
    }

    /**
     * 从文件加载提示词
     */
    private String loadPromptFromFile(Resource resource) {
        try {
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("加载提示词文件失败：{}", resource.getFilename(), e);
            return null;
        }
    }

    /**
     * 从 Resource 提取文件名
     */
    private String getFilenameFromResource(Resource resource) {
        try {
            String path = resource.getURL().getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (IOException e) {
            log.error("获取资源文件名失败", e);
            return null;
        }
    }

    /**
     * 获取提示词（带缓存）
     * 
     * @param promptName 提示词名称（不带扩展名）
     * @return 提示词内容
     */
    public String getPrompt(String promptName) {
        if (cacheEnabled && promptCache.containsKey(promptName)) {
            log.debug("从缓存获取提示词：{}", promptName);
            return promptCache.get(promptName);
        }
        
        // 缓存未命中，重新加载
        return loadPrompt(promptName);
    }

    /**
     * 加载单个提示词文件
     */
    private String loadPrompt(String promptName) {
        try {
            PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
            String pattern = promptBasePath + promptName + fileExtension;
            Resource[] resources = resolver.getResources(pattern);
            
            if (resources.length > 0) {
                String content = loadPromptFromFile(resources[0]);
                if (content != null && cacheEnabled) {
                    promptCache.put(promptName, content);
                }
                return content;
            }
            
            log.error("提示词文件不存在：{}", promptName);
            return null;
        } catch (IOException e) {
            log.error("加载提示词失败：{}", promptName, e);
            return null;
        }
    }

    /**
     * 获取提示词并替换占位符
     * 
     * @param promptName 提示词名称
     * @param placeholders 占位符替换 Map
     * @return 替换后的提示词
     */
    public String getPromptWithPlaceholders(String promptName, java.util.Map<String, String> placeholders) {
        String prompt = getPrompt(promptName);
        if (prompt == null) {
            return null;
        }
        
        for (java.util.Map.Entry<String, String> entry : placeholders.entrySet()) {
            prompt = prompt.replace(entry.getKey(), entry.getValue() != null ? entry.getValue() : "");
        }
        
        return prompt;
    }

    /**
     * 刷新提示词缓存
     * 重新从文件加载所有提示词
     */
    public void refreshCache() {
        log.info("刷新提示词缓存");
        promptCache.clear();
        try {
            preloadAllPrompts();
        } catch (IOException e) {
            log.error("刷新提示词缓存失败", e);
        }
    }

    /**
     * 刷新单个提示词缓存
     */
    public void refreshPrompt(String promptName) {
        log.info("刷新提示词：{}", promptName);
        promptCache.remove(promptName);
        loadPrompt(promptName);
    }

    /**
     * 获取所有已加载的提示词名称
     */
    public java.util.Set<String> getLoadedPromptNames() {
        return promptCache.keySet();
    }

    /**
     * 检查提示词是否存在
     */
    public boolean hasPrompt(String promptName) {
        return promptCache.containsKey(promptName);
    }
}
