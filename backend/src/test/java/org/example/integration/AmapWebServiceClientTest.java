package org.example.integration;

import org.example.dto.NearbyShop;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AmapWebServiceClientTest {
    @Test
    void balancesFoodAndDrinkAndRemovesDuplicatePois() {
        NearbyShop food1 = shop("food-1", "餐厅一", 100);
        NearbyShop food2 = shop("shared", "综合店", 200);
        NearbyShop drink1 = shop("drink-1", "咖啡馆", 120);
        NearbyShop duplicate = shop("shared", "综合店", 200);
        NearbyShop drink2 = shop("drink-2", "奶茶店", 300);

        List<NearbyShop> merged = AmapWebServiceClient.mergeBalanced(
                List.of(food1, food2),
                List.of(drink1, duplicate, drink2)
        );

        assertEquals(List.of("food-1", "drink-1", "shared", "drink-2"),
                merged.stream().map(NearbyShop::amapId).toList());
    }

    private NearbyShop shop(String id, String name, int distance) {
        return new NearbyShop(
                id, name, "餐饮服务", "其他", "050000",
                "测试地址", "重庆市", "重庆市", "沙坪坝区",
                "106.3", "29.6", distance, null, null, null, null
        );
    }
}
