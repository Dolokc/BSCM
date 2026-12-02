package org.example.dto;

public record NearbyShop(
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
        String navigationLatitude
) {
}
