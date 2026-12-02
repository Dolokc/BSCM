package org.example.service;

import org.example.dto.ShopView;

import java.util.List;

public interface FavoriteService {
    List<ShopView> listByUserId(Long userId);

    void add(Long userId, Long shopId);

    void remove(Long userId, Long shopId);
}
