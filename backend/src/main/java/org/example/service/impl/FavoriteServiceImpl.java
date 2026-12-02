package org.example.service.impl;

import org.example.dto.ShopView;
import org.example.entity.Shop;
import org.example.entity.UserShopFavorite;
import org.example.mapper.UserShopFavoriteMapper;
import org.example.service.FavoriteService;
import org.example.service.ShopService;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class FavoriteServiceImpl implements FavoriteService {
    private final UserShopFavoriteMapper favoriteMapper;
    private final ShopService shopService;

    public FavoriteServiceImpl(UserShopFavoriteMapper favoriteMapper, ShopService shopService) {
        this.favoriteMapper = favoriteMapper;
        this.shopService = shopService;
    }

    @Override
    public List<ShopView> listByUserId(Long userId) {
        return favoriteMapper.selectByUserId(userId).stream()
                .map(favorite -> shopService.findById(favorite.getShopId()))
                .filter(shop -> shop != null)
                .map(shop -> ShopView.from(shop, null, true))
                .toList();
    }

    @Override
    public void add(Long userId, Long shopId) {
        Shop shop = requireShop(shopId);
        if (favoriteMapper.selectByUserAndShop(userId, shop.getId()) != null) {
            return;
        }
        UserShopFavorite favorite = new UserShopFavorite();
        favorite.setUserId(userId);
        favorite.setShopId(shop.getId());
        favoriteMapper.insert(favorite);
    }

    @Override
    public void remove(Long userId, Long shopId) {
        if (shopId == null || shopId <= 0) {
            throw new ResponseStatusException(BAD_REQUEST, "店铺ID无效");
        }
        UserShopFavorite favorite = favoriteMapper.selectByUserAndShop(userId, shopId);
        if (favorite != null) {
            favoriteMapper.deleteById(favorite.getId());
        }
    }

    private Shop requireShop(Long shopId) {
        if (shopId == null || shopId <= 0) {
            throw new ResponseStatusException(BAD_REQUEST, "店铺ID无效");
        }
        Shop shop = shopService.findById(shopId);
        if (shop == null) {
            throw new ResponseStatusException(NOT_FOUND, "店铺不存在");
        }
        return shop;
    }
}
