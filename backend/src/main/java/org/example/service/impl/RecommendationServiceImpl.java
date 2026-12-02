package org.example.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.example.dto.MenuItem;
import org.example.dto.MenuItemCreateRequest;
import org.example.dto.MenuItemDetail;
import org.example.dto.NearbyShop;
import org.example.dto.ShopDetail;
import org.example.dto.ShopMapResponse;
import org.example.dto.ShopView;
import org.example.entity.Article;
import org.example.entity.Drink;
import org.example.entity.Food;
import org.example.entity.Shop;
import org.example.entity.ShopFoodDrink;
import org.example.integration.AmapWebServiceClient;
import org.example.mapper.ArticleMapper;
import org.example.mapper.DrinkMapper;
import org.example.mapper.FoodMapper;
import org.example.mapper.ShopFoodDrinkMapper;
import org.example.service.RecommendationService;
import org.example.service.ShopService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

@Service
public class RecommendationServiceImpl implements RecommendationService {
    private final ShopService shopService;
    private final FoodMapper foodMapper;
    private final DrinkMapper drinkMapper;
    private final ShopFoodDrinkMapper shopFoodDrinkMapper;
    private final ArticleMapper articleMapper;
    private final AmapWebServiceClient amapWebServiceClient;

    public RecommendationServiceImpl(ShopService shopService,
                                     FoodMapper foodMapper,
                                     DrinkMapper drinkMapper,
                                     ShopFoodDrinkMapper shopFoodDrinkMapper,
                                     ArticleMapper articleMapper,
                                     AmapWebServiceClient amapWebServiceClient) {
        this.shopService = shopService;
        this.foodMapper = foodMapper;
        this.drinkMapper = drinkMapper;
        this.shopFoodDrinkMapper = shopFoodDrinkMapper;
        this.articleMapper = articleMapper;
        this.amapWebServiceClient = amapWebServiceClient;
    }

    @Override
    public List<ShopDetail> listShops() {
        List<ShopDetail> result = new ArrayList<>();
        for (Shop shop : shopService.listAll()) {
            List<MenuItem> menuItems = listMenuItems(shop.getId());
            int foodCount = (int) menuItems.stream().filter(item -> "food".equals(item.type())).count();
            int drinkCount = (int) menuItems.stream().filter(item -> "drink".equals(item.type())).count();
            if (foodCount == 0) {
                continue;
            }
            result.add(new ShopDetail(shop.getId(), shop.getName(), shop.getCoverImage(), foodCount, drinkCount, menuItems));
        }
        return result;
    }

    @Override
    public List<ShopView> listNearbyShops(double longitude, double latitude, int radius) {
        return persistNearbyShops(amapWebServiceClient.searchNearbyShops(longitude, latitude, radius));
    }

    @Override
    public List<ShopView> listNearbyFoodShops(double longitude, double latitude, int radius) {
        return persistNearbyShops(amapWebServiceClient.searchNearbyFoodShops(longitude, latitude, radius));
    }

    @Override
    public ShopMapResponse getShopMap(double longitude, double latitude, int radius, String type) {
        List<ShopView> shops;
        if ("food".equalsIgnoreCase(type)) {
            shops = listNearbyFoodShops(longitude, latitude, radius);
        } else if ("drink".equalsIgnoreCase(type)) {
            shops = listNearbyShops(longitude, latitude, radius);
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "地图店铺类型只能是 food 或 drink");
        }

        List<ShopMapResponse.ShopMapMarker> markers = shops.stream()
                .map(ShopMapResponse.ShopMapMarker::from)
                .filter(Objects::nonNull)
                .toList();
        return new ShopMapResponse(
                new ShopMapResponse.MapPoint(longitude, latitude),
                radius,
                markers
        );
    }

    @Override
    public List<MenuItem> listMenuItemsByShopId(Long shopId) {
        requireShop(shopId);
        return listMenuItems(shopId);
    }

    @Override
    @Transactional
    public MenuItem addMenuItem(Long shopId, MenuItemCreateRequest request) {
        requireShop(shopId);
        if (request == null || isBlank(request.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "菜单名称不能为空");
        }
        if (!"food".equalsIgnoreCase(request.type()) && !"drink".equalsIgnoreCase(request.type())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "菜单类型只能是 food 或 drink");
        }

        String normalizedType = "drink".equalsIgnoreCase(request.type()) ? "drink" : "food";
        String normalizedName = request.name().trim();
        String introduction = normalizeIntroduction(request.introduction());
        MenuItem duplicate = listMenuItems(shopId).stream()
                .filter(item -> normalizedType.equals(item.type()))
                .filter(item -> normalizedName.equalsIgnoreCase(item.name()))
                .findFirst()
                .orElse(null);
        if (duplicate != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "这道菜单已经在店铺里了");
        }

        ShopFoodDrink relation = new ShopFoodDrink();
        MenuItem result;
        if ("drink".equals(normalizedType)) {
            Drink drink = new Drink();
            drink.setName(normalizedName);
            drink.setIntroduction(introduction);
            drink.setStatus(1);
            drinkMapper.insert(drink);
            relation.setDrinkId(drink.getId());
            result = new MenuItem(drink.getId(), drink.getName(), drink.getIntroduction(), drink.getStatus(), normalizedType);
        } else {
            Food food = new Food();
            food.setName(normalizedName);
            food.setIntroduction(introduction);
            food.setStatus(1);
            foodMapper.insert(food);
            relation.setFoodId(food.getId());
            result = new MenuItem(food.getId(), food.getName(), food.getIntroduction(), food.getStatus(), normalizedType);
        }
        relation.setShopId(shopId);
        shopFoodDrinkMapper.insert(relation);
        return result;
    }

    @Override
    public MenuItemDetail getMenuItemDetail(String type, Long itemId) {
        if (itemId == null || itemId <= 0 || (!"food".equalsIgnoreCase(type) && !"drink".equalsIgnoreCase(type))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "美食或饮品参数无效");
        }
        boolean drink = "drink".equalsIgnoreCase(type);
        String normalizedType = drink ? "drink" : "food";
        String name;
        String introduction;
        Integer status;
        ShopFoodDrink relation;
        if (drink) {
            Drink item = drinkMapper.selectById(itemId);
            if (item == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "饮品不存在");
            name = item.getName();
            introduction = item.getIntroduction();
            status = item.getStatus();
            relation = shopFoodDrinkMapper.selectByItem("drink", itemId);
        } else {
            Food item = foodMapper.selectById(itemId);
            if (item == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "食物不存在");
            name = item.getName();
            introduction = item.getIntroduction();
            status = item.getStatus();
            relation = shopFoodDrinkMapper.selectByItem("food", itemId);
        }
        Shop shop = relation == null ? null : shopService.findById(relation.getShopId());
        QueryWrapper<Article> articleWrapper = new QueryWrapper<>();
        articleWrapper.select("id").eq(drink ? "drink_id" : "food_id", itemId);
        List<Long> articleIds = articleMapper.selectObjs(articleWrapper);
        return new MenuItemDetail(itemId, name, introduction, status, normalizedType, shop, articleIds);
    }

    private List<MenuItem> listMenuItems(Long shopId) {
        List<MenuItem> result = new ArrayList<>();
        for (ShopFoodDrink relation : shopFoodDrinkMapper.selectByShopId(shopId)) {
            if (relation.getFoodId() != null) {
                Food food = foodMapper.selectById(relation.getFoodId());
                if (food != null) result.add(new MenuItem(food.getId(), food.getName(), food.getIntroduction(), food.getStatus(), "food"));
            }
            if (relation.getDrinkId() != null) {
                Drink drink = drinkMapper.selectById(relation.getDrinkId());
                if (drink != null) result.add(new MenuItem(drink.getId(), drink.getName(), drink.getIntroduction(), drink.getStatus(), "drink"));
            }
        }
        return result;
    }

    private List<ShopView> persistNearbyShops(List<NearbyShop> nearbyShops) {
        return deduplicateNearbyShops(nearbyShops).stream()
                .map(nearbyShop -> ShopView.from(
                        shopService.upsertFromNearby(nearbyShop),
                        nearbyShop.distanceMeters(),
                        false
                ))
                .toList();
    }

    private List<NearbyShop> deduplicateNearbyShops(List<NearbyShop> nearbyShops) {
        List<NearbyShop> uniqueShops = new ArrayList<>();
        for (NearbyShop nearbyShop : nearbyShops) {
            int duplicateIndex = findDuplicateIndex(uniqueShops, nearbyShop);
            if (duplicateIndex < 0) {
                uniqueShops.add(nearbyShop);
                continue;
            }

            NearbyShop existingShop = uniqueShops.get(duplicateIndex);
            if (isCloser(nearbyShop, existingShop)) {
                uniqueShops.set(duplicateIndex, nearbyShop);
            }
        }
        return uniqueShops;
    }

    private int findDuplicateIndex(List<NearbyShop> shops, NearbyShop candidate) {
        for (int index = 0; index < shops.size(); index++) {
            if (sameShop(shops.get(index), candidate)) {
                return index;
            }
        }
        return -1;
    }

    private boolean sameShop(NearbyShop left, NearbyShop right) {
        if (left == null || right == null) {
            return left == right;
        }

        String leftAmapId = normalize(left.amapId());
        String rightAmapId = normalize(right.amapId());
        if (!leftAmapId.isEmpty() && leftAmapId.equals(rightAmapId)) {
            return true;
        }

        String leftName = normalize(left.name());
        String rightName = normalize(right.name());
        String leftAddress = normalize(left.address());
        String rightAddress = normalize(right.address());
        return !leftName.isEmpty()
                && leftName.equals(rightName)
                && !leftAddress.isEmpty()
                && leftAddress.equals(rightAddress);
    }

    private boolean isCloser(NearbyShop candidate, NearbyShop existing) {
        Integer candidateDistance = candidate.distanceMeters();
        Integer existingDistance = existing.distanceMeters();
        if (candidateDistance == null) {
            return false;
        }
        return existingDistance == null || candidateDistance < existingDistance;
    }

    private String normalize(String value) {
        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private Shop requireShop(Long shopId) {
        if (shopId == null || shopId <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "店铺ID不能为空");
        }
        Shop shop = shopService.findById(shopId);
        if (shop == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "店铺不存在");
        return shop;
    }

    private String normalizeIntroduction(String introduction) {
        if (introduction == null) {
            return null;
        }
        String value = introduction.trim();
        return value.isEmpty() ? null : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
