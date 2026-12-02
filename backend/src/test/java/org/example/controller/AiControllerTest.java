package org.example.controller;

import org.example.dto.AiQueryRequest;
import org.example.dto.AiQueryResponse;
import org.example.dto.NearbyShop;
import org.example.integration.AmapWebServiceClient;
import org.example.util.AiQueryUtil;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiControllerTest {
    private final AiQueryUtil aiQueryUtil = mock(AiQueryUtil.class);
    private final AmapWebServiceClient amapWebServiceClient = mock(AmapWebServiceClient.class);
    private final AiController controller = new AiController(aiQueryUtil, amapWebServiceClient);

    @Test
    void loadsFoodShopsAndPassesThemToAi() {
        NearbyShop shop = new NearbyShop(
                "amap-1", "测试餐厅", "餐厅", "中餐", "050100",
                "大学城 1 号", "重庆市", "重庆市", "沙坪坝区",
                "106.3", "29.6", 120, null, null, null, null
        );
        List<NearbyShop> shops = List.of(shop);
        when(amapWebServiceClient.searchNearbyFoodShops(106.3, 29.6, 3000)).thenReturn(shops);
        when(aiQueryUtil.query("推荐附近餐厅", shops)).thenReturn("测试餐厅");
        when(aiQueryUtil.getModel()).thenReturn("qwen-plus");

        var result = controller.query(new AiQueryRequest("推荐附近餐厅", 106.3, 29.6, 3000, "food"));

        assertEquals("测试餐厅", ((AiQueryResponse) result.getData()).message());
        verify(amapWebServiceClient).searchNearbyFoodShops(106.3, 29.6, 3000);
        verify(aiQueryUtil).query(eq("推荐附近餐厅"), eq(shops));
    }

    @Test
    void keepsBackwardCompatibleQueriesWithoutLocation() {
        when(aiQueryUtil.query("什么是拿铁", List.of())).thenReturn("咖啡饮品");
        when(aiQueryUtil.getModel()).thenReturn("qwen-plus");

        var result = controller.query(new AiQueryRequest("什么是拿铁", null, null, null, null));

        assertEquals("咖啡饮品", ((AiQueryResponse) result.getData()).message());
        verify(aiQueryUtil).query("什么是拿铁", List.of());
    }

    @Test
    void usesExactCoffeeTypeForGeneralNearbyQuery() {
        NearbyShop coffeeShop = new NearbyShop(
                "coffee-1", "测试咖啡馆", "餐饮服务;咖啡厅", "咖啡", "050500",
                "大学城 2 号", "重庆市", "重庆市", "沙坪坝区",
                "106.3", "29.6", 200, null, null, null, null
        );
        List<NearbyShop> shops = List.of(coffeeShop);
        when(amapWebServiceClient.searchNearbyShopsByTypes(106.3, 29.6, 5000, "050500"))
                .thenReturn(shops);
        when(aiQueryUtil.query("附近有哪些咖啡厅", shops)).thenReturn("测试咖啡馆");

        controller.query(new AiQueryRequest("附近有哪些咖啡厅", 106.3, 29.6, 5000, "all"));

        verify(amapWebServiceClient).searchNearbyShopsByTypes(106.3, 29.6, 5000, "050500");
        verify(aiQueryUtil).query("附近有哪些咖啡厅", shops);
    }

    @Test
    void usesBalancedSearchForGeneralNearbyQuestion() {
        List<NearbyShop> shops = List.of();
        when(amapWebServiceClient.searchNearbyFoodAndDrinkShops(106.3, 29.6, 5000))
                .thenReturn(shops);
        when(aiQueryUtil.query("附近有什么店", shops)).thenReturn("暂无");

        controller.query(new AiQueryRequest("附近有什么店", 106.3, 29.6, 5000, "all"));

        verify(amapWebServiceClient).searchNearbyFoodAndDrinkShops(106.3, 29.6, 5000);
    }
}
