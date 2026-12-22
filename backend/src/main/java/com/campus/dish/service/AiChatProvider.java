package com.campus.dish.service;

import com.campus.dish.entity.AiChatMessage;

import java.util.List;

/**
 * AI 大模型接入扩展点。
 * 当前默认实现：MockAiChatProvider（规则化占位回复，不调用外部模型）。
 * 后续接入真实大模型（如豆包 / OpenAI / 本地 Ollama）时，新增一个实现类读取 app.ai.* 配置即可，
 * 业务层 AiAssistantService 无需改动。
 */
public interface AiChatProvider {

    String reply(String message, List<AiChatMessage> history);

    String name();
}