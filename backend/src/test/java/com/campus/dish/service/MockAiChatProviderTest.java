package com.campus.dish.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MockAiChatProviderTest {

    private final MockAiChatProvider provider = new MockAiChatProvider();

    @Test
    void shouldDeclareMockProviderName() {
        assertEquals("mock", provider.name());
    }

    @Test
    void shouldReplyToRecommendationQuestion() {
        String reply = provider.reply("今天吃什么？", java.util.List.of());
        assertTrue(reply.contains("为你推荐"));
        assertTrue(reply.contains("Mock"));
    }

    @Test
    void shouldReplyToWorkOrderQuestion() {
        String reply = provider.reply("整改工单怎么流转", java.util.List.of());
        assertTrue(reply.contains("状态机"));
        assertTrue(reply.contains("超时"));
    }

    @Test
    void unknownQuestionShouldMentionReservedMode() {
        String reply = provider.reply("随便问一个不相关的问题", java.util.List.of());
        assertTrue(reply.contains("预留模式"));
        assertFalse(reply.isBlank());
    }
}