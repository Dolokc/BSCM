package org.example.util;

import java.util.List;
import java.util.Optional;

public final class AiShopSearchIntent {
    private static final List<IntentRule> RULES = List.of(
            new IntentRule("050500", List.of("咖啡", "拿铁", "美式", "卡布奇诺", "摩卡")),
            new IntentRule("050600", List.of("奶茶", "茶饮", "果茶", "茶馆", "茶室")),
            new IntentRule("050700", List.of("冷饮", "冰淇淋", "冰激凌", "甜筒")),
            new IntentRule("050117", List.of("火锅", "串串", "冒菜"))
    );

    private AiShopSearchIntent() {
    }

    public static Optional<String> inferAmapTypes(String message) {
        if (message == null || message.isBlank()) {
            return Optional.empty();
        }
        String normalized = message.trim().toLowerCase();
        return RULES.stream()
                .filter(rule -> rule.keywords().stream().anyMatch(normalized::contains))
                .map(IntentRule::types)
                .findFirst();
    }

    private record IntentRule(String types, List<String> keywords) {
    }
}
