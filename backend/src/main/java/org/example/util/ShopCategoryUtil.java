package org.example.util;

import java.util.Locale;

/**
 * Maps the detailed POI classification returned by Amap to the business
 * categories used by the application.
 */
public final class ShopCategoryUtil {
    private ShopCategoryUtil() {
    }

    public static String classify(String name, String type, String typecode) {
        String nameText = normalize(name);
        String typeText = normalize(type);
        String allText = nameText + " " + typeText;

        // A shop name is usually more specific than Amap's broad POI type.
        String nameCategory = matchName(nameText);
        if (nameCategory != null) {
            return nameCategory;
        }

        String typeCategory = matchType(typeText);
        if (typeCategory != null) {
            return typeCategory;
        }

        String codeCategory = matchTypecode(typecode);
        if (codeCategory != null) {
            return codeCategory;
        }

        if (allText.contains("餐饮") || allText.contains("餐厅") || allText.contains("饭店")) {
            return "中餐";
        }
        return "其他";
    }

    private static String matchName(String text) {
        String[][] rules = {
                {"火锅", "火锅"}, {"串串", "串串香"}, {"冒菜", "冒菜"},
                {"烧烤", "烧烤"}, {"烤肉", "烤肉"}, {"烤鱼", "烤鱼"}, {"炸串", "炸串"},
                {"汉堡", "汉堡"}, {"炸鸡", "炸鸡"}, {"鸡排", "炸鸡"}, {"披萨", "披萨"},
                {"寿司", "寿司"}, {"日料", "日料"}, {"刺身", "日料"},
                {"米线", "米线"}, {"螺蛳粉", "粉面"}, {"酸辣粉", "粉面"},
                {"河粉", "粉面"}, {"粉面", "粉面"}, {"面馆", "面食"}, {"拉面", "面食"},
                {"面庄", "面食"}, {"面食", "面食"}, {"饺子", "饺子"}, {"抄手", "小吃"},
                {"小吃", "小吃"}, {"煎饼", "小吃"}, {"钵钵鸡", "小吃"}, {"豆花", "小吃"},
                {"快餐", "快餐"}, {"咖啡", "咖啡"}, {"奶茶", "奶茶"}, {"茶饮", "茶饮"},
                {"饮品", "饮品"}, {"冷饮", "冷饮"}, {"冰淇淋", "甜品"}, {"甜品", "甜品"},
                {"蛋糕", "烘焙"}, {"面包", "烘焙"}, {"烘焙", "烘焙"}, {"酒吧", "酒吧"}
        };
        return firstMatch(text, rules);
    }

    private static String matchType(String text) {
        String[][] rules = {
                {"火锅", "火锅"}, {"烧烤", "烧烤"}, {"烤肉", "烤肉"}, {"烤鱼", "烤鱼"},
                {"串串", "串串香"}, {"炸串", "炸串"}, {"汉堡", "汉堡"}, {"炸鸡", "炸鸡"},
                {"披萨", "披萨"}, {"寿司", "寿司"}, {"日料", "日料"},
                {"米线", "米线"}, {"粉面", "粉面"}, {"面食", "面食"}, {"饺子", "饺子"},
                {"小吃", "小吃"}, {"快餐", "快餐"}, {"川菜", "川菜"}, {"四川菜", "川菜"},
                {"湘菜", "湘菜"}, {"湖南菜", "湘菜"}, {"西餐", "西餐"}, {"咖啡", "咖啡"},
                {"奶茶", "奶茶"}, {"茶饮", "茶饮"}, {"茶艺馆", "茶饮"}, {"冷饮", "冷饮"},
                {"甜品", "甜品"}, {"糕点", "烘焙"}, {"面包", "烘焙"}, {"酒吧", "酒吧"},
                {"快餐厅", "快餐"}, {"中餐厅", "中餐"}
        };
        return firstMatch(text, rules);
    }

    private static String matchTypecode(String typecode) {
        if (typecode == null || typecode.isBlank()) {
            return null;
        }
        String code = typecode.split("\\|")[0].trim();
        return switch (code) {
            case "050117" -> "火锅";
            case "050102" -> "川菜";
            case "050108" -> "湘菜";
            case "050300" -> "快餐";
            case "050400" -> "茶饮";
            case "050500" -> "咖啡";
            case "050600" -> "茶饮";
            case "050700" -> "冷饮";
            default -> null;
        };
    }

    private static String firstMatch(String text, String[][] rules) {
        for (String[] rule : rules) {
            if (text.contains(rule[0])) {
                return rule[1];
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }
}
