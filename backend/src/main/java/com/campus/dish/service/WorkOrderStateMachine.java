package com.campus.dish.service;

import com.campus.dish.common.BusinessException;

import java.util.Map;
import java.util.Set;

/**
 * 食安/整改工单状态机（纯逻辑，便于单元测试）：
 *   PENDING ──start──▶ PROCESSING ──rectify──▶ RECTIFIED ──confirm──▶ CONFIRMED ──close──▶ CLOSED
 *                          ▲                        │
 *                          └────── reject ──────────┘
 * 任意未关闭状态可由管理员/食堂负责人 close（强制归档）。
 */
public final class WorkOrderStateMachine {

    public static final String PENDING = "PENDING";
    public static final String PROCESSING = "PROCESSING";
    public static final String RECTIFIED = "RECTIFIED";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CLOSED = "CLOSED";

    private static final Map<String, Set<String>> ALLOWED = Map.of(
            PENDING, Set.of(PROCESSING, CLOSED),
            PROCESSING, Set.of(RECTIFIED, CLOSED),
            RECTIFIED, Set.of(CONFIRMED, PROCESSING, CLOSED),
            CONFIRMED, Set.of(CLOSED),
            CLOSED, Set.of()
    );

    private WorkOrderStateMachine() {
    }

    public static boolean canTransit(String from, String to) {
        if (from == null || to == null) {
            return false;
        }
        return ALLOWED.getOrDefault(from, Set.of()).contains(to);
    }

    public static void assertCanTransit(String from, String to) {
        if (!canTransit(from, to)) {
            throw BusinessException.of("工单状态不允许从 " + from + " 流转到 " + to);
        }
    }

    public static boolean isKnownState(String state) {
        return ALLOWED.containsKey(state);
    }

    public static boolean isClosed(String state) {
        return CLOSED.equals(state);
    }

    public static Set<String> nextStates(String from) {
        return ALLOWED.getOrDefault(from, Set.of());
    }
}