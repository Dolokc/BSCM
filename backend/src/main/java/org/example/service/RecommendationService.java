package org.example.service;

import org.example.dto.NearbyShop;
import org.example.dto.MenuItem;
import org.example.dto.MenuItemCreateRequest;
import org.example.dto.MenuItemDetail;
import org.example.dto.ShopDetail;
import org.example.dto.ShopMapResponse;
import org.example.dto.ShopView;

import java.util.List;

public interface RecommendationService {
    List<ShopDetail> listShops();

    List<ShopView> listNearbyShops(double longitude,
                                   double latitude,
                                   int radius);

    List<ShopView> listNearbyFoodShops(double longitude,
                                       double latitude,
                                       int radius);

    ShopMapResponse getShopMap(double longitude,
                               double latitude,
                               int radius,
                               String type);

    List<MenuItem> listMenuItemsByShopId(Long shopId);

    MenuItem addMenuItem(Long shopId, MenuItemCreateRequest request);

    MenuItemDetail getMenuItemDetail(String type, Long itemId);
}
