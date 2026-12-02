package org.example.util;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.example.dto.AiKnowledgeDocument;
import org.example.entity.Article;
import org.example.entity.Drink;
import org.example.entity.Food;
import org.example.entity.Shop;
import org.example.entity.ShopFoodDrink;
import org.example.mapper.ArticleMapper;
import org.example.mapper.DrinkMapper;
import org.example.mapper.FoodMapper;
import org.example.mapper.ShopFoodDrinkMapper;
import org.example.mapper.ShopMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Retrieves relevant facts from the application's own shop, menu and note data.
 * It is intentionally database-backed and dependency-free; vector retrieval can
 * be added later without changing the AI conversation API.
 */
@Component
public class AiKnowledgeRetriever {
    private static final int MAX_DOCUMENTS = 8;
    private static final int MAX_SOURCE_CONTENT_LENGTH = 1800;
    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\u4e00-\\u9fff]{2,}|[a-zA-Z0-9]{2,}");

    private final ShopMapper shopMapper;
    private final FoodMapper foodMapper;
    private final DrinkMapper drinkMapper;
    private final ShopFoodDrinkMapper shopFoodDrinkMapper;
    private final ArticleMapper articleMapper;

    public AiKnowledgeRetriever(
            ShopMapper shopMapper,
            FoodMapper foodMapper,
            DrinkMapper drinkMapper,
            ShopFoodDrinkMapper shopFoodDrinkMapper,
            ArticleMapper articleMapper
    ) {
        this.shopMapper = shopMapper;
        this.foodMapper = foodMapper;
        this.drinkMapper = drinkMapper;
        this.shopFoodDrinkMapper = shopFoodDrinkMapper;
        this.articleMapper = articleMapper;
    }

    public List<AiKnowledgeDocument> retrieve(String query) {
        List<String> tokens = buildTokens(query);
        if (tokens.isEmpty()) {
            return List.of();
        }

        Map<Long, Food> foods = mapFoods();
        Map<Long, Drink> drinks = mapDrinks();
        List<AiKnowledgeDocument> documents = new ArrayList<>();

        for (Shop shop : shopMapper.selectList(Wrappers.emptyWrapper())) {
            StringBuilder text = new StringBuilder()
                    .append(value(shop.getName())).append(' ')
                    .append(value(shop.getCategory())).append(' ')
                    .append(value(shop.getType())).append(' ')
                    .append(value(shop.getAddress())).append(' ')
                    .append(value(shop.getBusinessArea())).append(' ')
                    .append(value(shop.getDistrict()));
            for (ShopFoodDrink relation : shopFoodDrinkMapper.selectByShopId(shop.getId())) {
                if (relation.getFoodId() != null && foods.containsKey(relation.getFoodId())) {
                    text.append(' ').append(value(foods.get(relation.getFoodId()).getName()));
                }
                if (relation.getDrinkId() != null && drinks.containsKey(relation.getDrinkId())) {
                    text.append(' ').append(value(drinks.get(relation.getDrinkId()).getName()));
                }
            }
            documents.add(new AiKnowledgeDocument(
                    "店铺",
                    String.valueOf(shop.getId()),
                    value(shop.getName()),
                    buildShopContent(shop, text.toString())
            ));
        }

        for (Food food : foods.values()) {
            documents.add(new AiKnowledgeDocument(
                    "美食",
                    String.valueOf(food.getId()),
                    value(food.getName()),
                    "名称=" + value(food.getName()) + "；介绍=" + value(food.getIntroduction())
            ));
        }
        for (Drink drink : drinks.values()) {
            documents.add(new AiKnowledgeDocument(
                    "饮品",
                    String.valueOf(drink.getId()),
                    value(drink.getName()),
                    "名称=" + value(drink.getName()) + "；介绍=" + value(drink.getIntroduction())
            ));
        }

        for (Article article : articleMapper.selectList(Wrappers.<Article>lambdaQuery()
                .eq(Article::isStatus, false)
                .orderByDesc(Article::getPublishedAt))) {
            documents.add(new AiKnowledgeDocument(
                    "用户笔记",
                    String.valueOf(article.getId()),
                    value(article.getTitle()),
                    "标题=" + value(article.getTitle()) + "；内容=" + truncate(value(article.getContent()))
            ));
        }

        return documents.stream()
                .map(document -> new ScoredDocument(document, score(document, tokens)))
                .filter(item -> item.score() > 0)
                .sorted(Comparator.comparingInt(ScoredDocument::score).reversed())
                .limit(MAX_DOCUMENTS)
                .map(ScoredDocument::document)
                .toList();
    }

    private Map<Long, Food> mapFoods() {
        Map<Long, Food> result = new HashMap<>();
        foodMapper.selectList(Wrappers.emptyWrapper()).forEach(food -> result.put(food.getId(), food));
        return result;
    }

    private Map<Long, Drink> mapDrinks() {
        Map<Long, Drink> result = new HashMap<>();
        drinkMapper.selectList(Wrappers.emptyWrapper()).forEach(drink -> result.put(drink.getId(), drink));
        return result;
    }

    private int score(AiKnowledgeDocument document, List<String> tokens) {
        String text = normalize(document.title() + " " + document.content());
        int score = 0;
        for (String token : tokens) {
            if (text.contains(token)) {
                score += token.length() >= 3 ? 2 : 1;
            }
        }
        return score;
    }

    private List<String> buildTokens(String query) {
        String normalized = normalize(query);
        if (normalized.isEmpty()) {
            return List.of();
        }

        Set<String> tokens = new HashSet<>();
        Matcher matcher = TOKEN_PATTERN.matcher(normalized);
        while (matcher.find()) {
            String token = matcher.group();
            tokens.add(token);
            if (containsChinese(token)) {
                for (int size = 2; size <= Math.min(4, token.length()); size++) {
                    for (int start = 0; start + size <= token.length(); start++) {
                        tokens.add(token.substring(start, start + size));
                    }
                }
            }
        }
        return new ArrayList<>(tokens);
    }

    private String buildShopContent(Shop shop, String menuText) {
        return "名称=" + value(shop.getName())
                + "；分类=" + value(shop.getCategory())
                + "；类型=" + value(shop.getType())
                + "；地址=" + value(shop.getAddress())
                + "；商圈=" + value(shop.getBusinessArea())
                + "；区域=" + value(shop.getDistrict())
                + "；电话=" + value(shop.getTelephone())
                + "；菜单=" + truncate(menuText);
    }

    private boolean containsChinese(String value) {
        return value.codePoints().anyMatch(codePoint -> codePoint >= 0x4E00 && codePoint <= 0x9FFF);
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private String value(String value) {
        return value == null || value.isBlank() ? "未提供" : value.trim();
    }

    private String truncate(String value) {
        return value.length() <= MAX_SOURCE_CONTENT_LENGTH
                ? value
                : value.substring(0, MAX_SOURCE_CONTENT_LENGTH) + "…";
    }

    private record ScoredDocument(AiKnowledgeDocument document, int score) {
    }
}
