package org.example.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiShopSearchIntentTest {
    @Test
    void recognizesCoffeeQuestions() {
        assertEquals("050500", AiShopSearchIntent.inferAmapTypes("附近有哪些咖啡厅").orElseThrow());
        assertEquals("050500", AiShopSearchIntent.inferAmapTypes("想喝一杯拿铁").orElseThrow());
    }

    @Test
    void recognizesOtherSpecificCategories() {
        assertEquals("050600", AiShopSearchIntent.inferAmapTypes("推荐一家奶茶店").orElseThrow());
        assertEquals("050117", AiShopSearchIntent.inferAmapTypes("附近有什么火锅").orElseThrow());
    }

    @Test
    void leavesGeneralRestaurantQuestionsUnclassified() {
        assertTrue(AiShopSearchIntent.inferAmapTypes("推荐附近餐厅").isEmpty());
    }
}
