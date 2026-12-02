package org.example.dto;

import java.util.List;

public record ShopDetail(
        Long id,
        String name,
        String coverImage,
        int foodCount,
        int drinkCount,
        List<MenuItem> menuItems
) {
}
