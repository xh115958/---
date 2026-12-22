package com.campus.dish.service;

import com.campus.dish.entity.AiChatMessage;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 预留阶段的 Mock Provider：按关键词返回规则化回复，并明确提示当前不是真实大模型。
 */
@Component
public class MockAiChatProvider implements AiChatProvider {

    @Override
    public String reply(String message, List<AiChatMessage> history) {
        String msg = message == null ? "" : message.trim().toLowerCase();
        if (msg.contains("你好") || msg.contains("hi") || msg.contains("hello") || msg.contains("你是谁")) {
            return "你好，我是食光 AI 助手（当前为预留 Mock 模式）。我可以帮你了解选餐推荐、评价规则和整改工单流程；接入真实大模型后将结合你的口味画像给出个性化建议。";
        }
        if (msg.contains("吃什么") || msg.contains("推荐") || msg.contains("饿") || msg.contains("选餐")) {
            return "选餐建议：登录后可在首页「为你推荐」查看混合推荐（内容画像 + 协同过滤 + 热门兜底），每条推荐都带有策略标签和推荐理由；也可以去「找菜」按食堂、价格、辣度筛选。（当前为预留 Mock 模式，暂未调用真实大模型。）";
        }
        if (msg.contains("评价") || msg.contains("差评") || msg.contains("打分")) {
            return "评价会经过管理员审核后计入菜品评分；综合分 = 口味 50% + 性价比 30% + 卫生 20%。如果评价中出现食安关键词或综合分过低，审核通过后会自动生成食安/整改工单并通知商家与食堂负责人。（当前为预留 Mock 模式。）";
        }
        if (msg.contains("工单") || msg.contains("整改") || msg.contains("食安") || msg.contains("卫生")) {
            return "整改工单采用状态机：待处理 → 处理中 → 已整改 → 已验收 → 已关闭；验收不通过可退回处理中，超时未整改会自动升级并通知管理员和食堂负责人。（当前为预留 Mock 模式。）";
        }
        if (msg.contains("预约") || msg.contains("积分") || msg.contains("取餐")) {
            return "预约取餐与积分体系目前处于预留阶段：通知中心已预留 RESERVATION 类型，后续接入预约模块时会复用消息通知与工单能力。（当前为预留 Mock 模式。）";
        }
        if (msg.contains("缓存") || msg.contains("redis") || msg.contains("对象存储") || msg.contains("minio")) {
            return "系统已接入 Redis 缓存（不可用时自动降级为本地缓存）与 MinIO/S3 兼容对象存储；管理员可在系统状态接口查看缓存命中率与存储实现。（当前为预留 Mock 模式。）";
        }
        return "当前 AI 智能问答助手处于预留模式（Mock Provider），已预留 /api/ai/status、/api/ai/chat、/api/ai/history 接口与会话记录表。接入真实大模型后，这里会返回基于校园菜品数据的智能回答。你可以先问我“今天吃什么”“评价怎么审核”“整改工单怎么流转”。";
    }

    @Override
    public String name() {
        return "mock";
    }
}