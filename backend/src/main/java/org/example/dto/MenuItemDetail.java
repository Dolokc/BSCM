package org.example.dto;

import org.example.entity.Shop;

import java.util.List;

public record MenuItemDetail(
        Long id,
        String name,
        String introduction,
        Integer status,
        String type,
        Shop shop,
        List<Long> articleIds
) {
}
