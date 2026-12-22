package com.campus.dish.controller;

import com.campus.dish.common.Result;
import com.campus.dish.dto.AiChatRequest;
import com.campus.dish.dto.AiChatResponse;
import com.campus.dish.dto.AiMessageVO;
import com.campus.dish.dto.AiStatusVO;
import com.campus.dish.security.AuditLog;
import com.campus.dish.security.PublicApi;
import com.campus.dish.service.AiAssistantService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 智能问答助手（预留）：接口与表结构已就绪，接入真实大模型时替换 Provider 即可。
 */
@Tag(name = "AI 智能问答助手（预留）")
@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiAssistantService aiAssistantService;

    @Operation(summary = "助手状态：是否启用、Provider、欢迎语、快捷问题（公开）")
    @PublicApi
    @GetMapping("/status")
    public Result<AiStatusVO> status() {
        return Result.ok(aiAssistantService.status());
    }

    @Operation(summary = "发送消息（需登录，当前为 Mock Provider 占位回复）")
    @AuditLog(module = "AI助手", action = "AI对话", targetType = "AI")
    @PostMapping("/chat")
    public Result<AiChatResponse> chat(@Valid @RequestBody AiChatRequest request) {
        return Result.ok(aiAssistantService.chat(request));
    }

    @Operation(summary = "查询会话历史")
    @GetMapping("/history")
    public Result<List<AiMessageVO>> history(@RequestParam String sessionId) {
        return Result.ok(aiAssistantService.history(sessionId));
    }
}