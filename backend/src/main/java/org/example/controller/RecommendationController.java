package org.example.controller;

import org.example.dto.NearbyShop;
import org.example.dto.MenuItem;
import org.example.dto.MenuItemCreateRequest;
import org.example.dto.MenuItemDetail;
import org.example.dto.Result;
import org.example.dto.ShopDetail;
import org.example.dto.ShopMapResponse;
import org.example.dto.ShopView;
import org.example.service.RecommendationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recommendations")
public class RecommendationController {
    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    @GetMapping("/shops")
    public Result listShops() {
        List<ShopDetail> shopDetails = recommendationService.listShops();
        return Result.ok(shopDetails);
    }

    @GetMapping("/food-shops")
    public Result listFoodShops(@RequestParam double longitude,
                                @RequestParam double latitude,
                                @RequestParam(defaultValue = "5000") int radius) {
        List<ShopView> shops = recommendationService.listNearbyFoodShops(longitude, latitude, radius);
        return Result.ok(shops);
    }

    @GetMapping("/nearby-shops")
    public Result listNearbyShops(@RequestParam double longitude,
                                  @RequestParam double latitude,
                                  @RequestParam(defaultValue = "5000") int radius) {
        List<ShopView> shops = recommendationService.listNearbyShops(longitude, latitude, radius);
        return Result.ok(shops);
    }

    @GetMapping("/map/shops")
    public Result getShopMap(@RequestParam double longitude,
                             @RequestParam double latitude,
                             @RequestParam(defaultValue = "5000") int radius,
                             @RequestParam(defaultValue = "food") String type) {
        ShopMapResponse map = recommendationService.getShopMap(longitude, latitude, radius, type);
        return Result.ok(map);
    }

    @GetMapping("/shops/{shopId}/menu-items")
    public Result listMenuItems(@PathVariable Long shopId) {
        List<MenuItem> menuItems = recommendationService.listMenuItemsByShopId(shopId);
        return Result.ok(menuItems);
    }

    @PostMapping("/shops/{shopId}/menu-items")
    public Result addMenuItem(@PathVariable Long shopId,
                              @RequestBody MenuItemCreateRequest request) {
        return Result.ok(recommendationService.addMenuItem(shopId, request));
    }

    @GetMapping("/menu-items/{type}/{itemId}")
    public Result getMenuItem(@PathVariable String type, @PathVariable Long itemId) {
        MenuItemDetail menuItemDetail = recommendationService.getMenuItemDetail(type, itemId);

        return Result.ok(menuItemDetail);
    }
}
