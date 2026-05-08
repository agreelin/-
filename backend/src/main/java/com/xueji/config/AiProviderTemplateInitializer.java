package com.xueji.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xueji.entity.AiProviderTemplate;
import com.xueji.mapper.AiProviderTemplateMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AiProviderTemplateInitializer implements CommandLineRunner {

    private final AiProviderTemplateMapper aiProviderTemplateMapper;

    @Override
    public void run(String... args) {
        try {
            initTemplate("DeepSeek", "deepseek", "https://api.deepseek.com/v1",
                    "[\"deepseek-chat\",\"deepseek-reasoner\"]", "deepseek-chat",
                    "https://platform.deepseek.com/api-docs/", 1);
            initTemplate("Gemini", "gemini", "https://generativelanguage.googleapis.com/v1beta/openai",
                    "[\"gemini-2.0-flash\",\"gemini-2.0-flash-thinking-exp\",\"gemini-1.5-pro\",\"gemini-1.5-flash\"]",
                    "gemini-2.0-flash", "https://ai.google.dev/gemini-api/docs", 2);
            initTemplate("OpenAI", "openai", "https://api.openai.com/v1",
                    "[\"gpt-4o\",\"gpt-4o-mini\",\"gpt-4-turbo\",\"gpt-3.5-turbo\"]",
                    "gpt-4o-mini", "https://platform.openai.com/docs", 3);
            initTemplate("Claude", "claude", "https://api.anthropic.com/v1",
                    "[\"claude-opus-4-5\",\"claude-sonnet-4-5\",\"claude-haiku-4-5\"]",
                    "claude-sonnet-4-5", "https://docs.anthropic.com/en/api/getting-started", 4);
        } catch (Exception exception) {
            log.warn("初始化 AI 提供商模板失败: {}", exception.getMessage());
        }
    }

    private void initTemplate(String name, String slug, String baseUrl, String models,
                              String defaultModel, String apiDocUrl, Integer sortOrder) {
        AiProviderTemplate exists = aiProviderTemplateMapper.selectOne(
                new LambdaQueryWrapper<AiProviderTemplate>()
                        .eq(AiProviderTemplate::getSlug, slug)
                        .last("limit 1")
        );
        if (exists != null) {
            exists.setName(name);
            exists.setBaseUrl(baseUrl);
            exists.setModels(models);
            exists.setDefaultModel(defaultModel);
            exists.setApiDocUrl(apiDocUrl);
            exists.setSortOrder(sortOrder);
            exists.setIsActive(1);
            aiProviderTemplateMapper.updateById(exists);
            return;
        }

        AiProviderTemplate template = new AiProviderTemplate();
        template.setName(name);
        template.setSlug(slug);
        template.setBaseUrl(baseUrl);
        template.setModels(models);
        template.setDefaultModel(defaultModel);
        template.setAuthHeader("Authorization");
        template.setAuthPrefix("Bearer");
        template.setApiDocUrl(apiDocUrl);
        template.setSortOrder(sortOrder);
        template.setIsActive(1);
        aiProviderTemplateMapper.insert(template);
    }
}
