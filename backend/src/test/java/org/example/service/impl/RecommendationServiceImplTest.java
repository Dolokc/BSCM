package org.example.service.impl;

import org.example.dto.NearbyShop;
import org.example.dto.ShopMapResponse;
import org.example.dto.ShopView;
import org.example.entity.Shop;
import org.example.integration.AmapWebServiceClient;
import org.example.mapper.ArticleMapper;
import org.example.mapper.DrinkMapper;
import org.example.mapper.FoodMapper;
import org.example.mapper.ShopFoodDrinkMapper;
import org.example.service.ShopService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceImplTest {
    private final ShopService shopService = mock(ShopService.class);
    private final AmapWebServiceClient amapWebServiceClient = mock(AmapWebServiceClient.class);
    private final RecommendationServiceImpl service = new RecommendationServiceImpl(
            shopService,
            mock(FoodMapper.class),
            mock(DrinkMapper.class),
            mock(ShopFoodDrinkMapper.class),
            mock(ArticleMapper.class),
            amapWebServiceClient
    );

    @Test
    void keepsOnlyTheNearestResultForTheSameShop() {
        NearbyShop farther = nearbyShop("amap-1", "同一家店", "100号", 300);
        NearbyShop nearest = nearbyShop("amap-1", "同一家店", "100号", 80);
        NearbyShop other = nearbyShop("amap-2", "另一家店", "200号", 120);
        when(amapWebServiceClient.searchNearbyFoodShops(120, 30, 5000))
                .thenReturn(List.of(farther, nearest, other));
        when(shopService.upsertFromNearby(any(NearbyShop.class)))
                .thenAnswer(invocation -> toShop(invocation.getArgument(0)));

        List<ShopView> result = service.listNearbyFoodShops(120, 30, 5000);

        assertEquals(2, result.size());
        assertEquals("amap-1", result.get(0).amapId());
        assertEquals(80, result.get(0).distanceMeters());
        assertEquals("amap-2", result.get(1).amapId());
    }

    @Test
    void treatsResultsWithTheSameNameAndAddressAsTheSameShop() {
        NearbyShop farther = nearbyShop("amap-1", "同一家店", "100号", 300);
        NearbyShop nearest = nearbyShop("amap-2", " 同一家店 ", " 100号 ", 80);
        when(amapWebServiceClient.searchNearbyShops(120, 30, 5000))
                .thenReturn(List.of(farther, nearest));
        when(shopService.upsertFromNearby(any(NearbyShop.class)))
                .thenAnswer(invocation -> toShop(invocation.getArgument(0)));

        List<ShopView> result = service.listNearbyShops(120, 30, 5000);

        assertEquals(1, result.size());
        assertEquals("amap-2", result.get(0).amapId());
        assertEquals(80, result.get(0).distanceMeters());
    }

    @Test
    void buildsMapResponseWithUserLocationAndShopMarkers() {
        NearbyShop shop = nearbyShop("amap-1", "店铺", "100号", 80);
        when(amapWebServiceClient.searchNearbyFoodShops(120, 30, 5000))
                .thenReturn(List.of(shop));
        when(shopService.upsertFromNearby(any(NearbyShop.class)))
                .thenAnswer(invocation -> toShop(invocation.getArgument(0)));

        ShopMapResponse result = service.getShopMap(120, 30, 5000, "food");

        assertEquals(120, result.userLocation().longitude());
        assertEquals(30, result.userLocation().latitude());
        assertEquals(5000, result.radiusMeters());
        assertEquals(1, result.shops().size());
        assertEquals(120, result.shops().get(0).longitude());
        assertEquals(30, result.shops().get(0).latitude());
        assertEquals(80, result.shops().get(0).distanceMeters());
    }

    private NearbyShop nearbyShop(String amapId, String name, String address, int distance) {
        return new NearbyShop(
                amapId, name, "餐饮服务", "餐厅", "050100", address,
                "省", "市", "区", "120", "30", distance,
                null, null, null, null
        );
    }

    private Shop toShop(NearbyShop nearbyShop) {
        Shop shop = new Shop();
        shop.setId((long) Math.abs(nearbyShop.amapId().hashCode()));
        shop.setAmapId(nearbyShop.amapId());
        shop.setName(nearbyShop.name());
        shop.setAddress(nearbyShop.address());
        shop.setLongitude(nearbyShop.longitude());
        shop.setLatitude(nearbyShop.latitude());
        return shop;
    }
}
