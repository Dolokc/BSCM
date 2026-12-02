package org.example.dto;

import org.example.entity.Shop;

public record ShopView(
        Long id,
        String amapId,
        String name,
        String type,
        String category,
        String typecode,
        String address,
        String province,
        String city,
        String district,
        String longitude,
        String latitude,
        Integer distanceMeters,
        String telephone,
        String businessArea,
        String navigationLongitude,
        String navigationLatitude,
        String coverImage,
        boolean favorite
) {
    public static ShopView from(Shop shop, Integer distanceMeters, boolean favorite) {
        return new ShopView(
                shop.getId(),
                shop.getAmapId(),
                shop.getName(),
                shop.getType(),
                shop.getCategory(),
                shop.getTypecode(),
                shop.getAddress(),
                shop.getProvince(),
                shop.getCity(),
                shop.getDistrict(),
                shop.getLongitude(),
                shop.getLatitude(),
                distanceMeters,
                shop.getTelephone(),
                shop.getBusinessArea(),
                shop.getNavigationLongitude(),
                shop.getNavigationLatitude(),
                shop.getCoverImage(),
                favorite
        );
    }
}
