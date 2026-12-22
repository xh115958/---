package com.campus.dish.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.dish.dto.AiChatRequest;
import com.campus.dish.dto.AiChatResponse;
import com.campus.dish.dto.AiMessageVO;
import com.campus.dish.dto.AiStatusVO;
import com.campus.dish.entity.AiChatMessage;
import com.campus.dish.mapper.AiChatMessageMapper;
import com.campus.dish.security.LoginUser;
import com.campus.dish.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * AI 智能问答助手（预留）：当前使用 Mock Provider，仅做规则化回复并保存会话记录。
 * 后续接入真实大模型：实现 AiChatProvider + 修改 app.ai.provider / app.ai.enabled 即可。
 */
@Service
@RequiredArgsConstructor
public class AiAssistantService {

    private static final List<String> QUICK_QUESTIONS = List.of(
            "今天吃什么？",
            "评价审核规则是什么？",
            "整改工单怎么流转？",
            "系统用了哪些缓存和对象存储？"
    );

    private final AiChatMessageMapper messageMapper;
    private final AiChatProvider chatProvider;

    @Value("${app.ai.enabled:false}")
    private boolean enabled;

    @Value("${app.ai.provider:mock}")
    private String provider;

    @Value("${app.ai.name:食光 AI 助手}")
    private String name;

    @Value("${app.ai.welcome:你好，我是食光 AI 助手。}")
    private String welcome;

    @Value("${app.ai.model:}")
    private String model;

    public AiStatusVO status() {
        boolean mock = "mock".equalsIgnoreCase(chatProvider.name());
        return new AiStatusVO(enabled, provider, name, welcome, StringUtils.hasText(model) ? model : null,
                !enabled || mock, QUICK_QUESTIONS);
    }

    @Transactional(rollbackFor = Exception.class)
    public AiChatResponse chat(AiChatRequest req) {
        LoginUser user = UserContext.require();
        String message = req.message().trim();
        String sessionId = StringUtils.hasText(req.sessionId()) ? req.sessionId().trim()
                : "ai-" + UUID.randomUUID().toString().substring(0, 8);
        List<AiChatMessage> history = recentHistory(user.id(), sessionId, 6);

        AiChatMessage userMsg = new AiChatMessage();
        userMsg.setUserId(user.id());
        userMsg.setSessionId(sessionId);
        userMsg.setRole("USER");
        userMsg.setContent(message);
        userMsg.setCreateTime(LocalDateTime.now());
        messageMapper.insert(userMsg);

        String reply = chatProvider.reply(message, history);
        LocalDateTime now = LocalDateTime.now();
        AiChatMessage assistantMsg = new AiChatMessage();
        assistantMsg.setUserId(user.id());
        assistantMsg.setSessionId(sessionId);
        assistantMsg.setRole("ASSISTANT");
        assistantMsg.setContent(reply.length() > 2000 ? reply.substring(0, 2000) : reply);
        assistantMsg.setCreateTime(now);
        messageMapper.insert(assistantMsg);

        boolean mock = "mock".equalsIgnoreCase(chatProvider.name());
        return new AiChatResponse(reply, sessionId, chatProvider.name(), !enabled || mock, now);
    }

    public List<AiMessageVO> history(String sessionId) {
        LoginUser user = UserContext.require();
        if (!StringUtils.hasText(sessionId)) {
            return List.of();
        }
        List<AiChatMessage> list = messageMapper.selectList(Wrappers.<AiChatMessage>lambdaQuery()
                .eq(AiChatMessage::getUserId, user.id())
                .eq(AiChatMessage::getSessionId, sessionId)
                .orderByAsc(AiChatMessage::getCreateTime)
                .orderByAsc(AiChatMessage::getId)
                .last("LIMIT 100"));
        List<AiMessageVO> result = new ArrayList<>(list.size());
        for (AiChatMessage m : list) {
            result.add(new AiMessageVO(m.getId(), m.getRole(), m.getContent(), m.getCreateTime()));
        }
        return result;
    }

    private List<AiChatMessage> recentHistory(Long userId, String sessionId, int limit) {
        List<AiChatMessage> desc = messageMapper.selectList(Wrappers.<AiChatMessage>lambdaQuery()
                .eq(AiChatMessage::getUserId, userId)
                .eq(AiChatMessage::getSessionId, sessionId)
                .orderByDesc(AiChatMessage::getCreateTime)
                .orderByDesc(AiChatMessage::getId)
                .last("LIMIT " + limit));
        List<AiChatMessage> asc = new ArrayList<>(desc);
        Collections.reverse(asc);
        return asc;
    }
}