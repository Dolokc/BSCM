package org.example.dto;

import java.util.List;

public record ShopMapResponse(
        MapPoint userLocation,
        int radiusMeters,
        List<ShopMapMarker> shops
) {
    public record MapPoint(double longitude, double latitude) {
    }

    public record ShopMapMarker(
            Long id,
            String amapId,
            String name,
            String address,
            Double longitude,
            Double latitude,
            Double navigationLongitude,
            Double navigationLatitude,
            Integer distanceMeters,
            String coverImage
    ) {
        public static ShopMapMarker from(ShopView shop) {
            Double longitude = parseCoordinate(shop.longitude());
            Double latitude = parseCoordinate(shop.latitude());
            if (longitude == null || latitude == null) {
                return null;
            }
            return new ShopMapMarker(
                    shop.id(),
                    shop.amapId(),
                    shop.name(),
                    shop.address(),
                    longitude,
                    latitude,
                    parseCoordinate(shop.navigationLongitude()),
                    parseCoordinate(shop.navigationLatitude()),
                    shop.distanceMeters(),
                    shop.coverImage()
            );
        }

        private static Double parseCoordinate(String value) {
            if (value == null || value.isBlank()) {
                return null;
            }
            try {
                return Double.valueOf(value.trim());
            } catch (NumberFormatException exception) {
                return null;
            }
        }
    }
}
