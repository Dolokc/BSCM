package org.example.integration;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import org.apache.hc.core5.net.URIBuilder;
import org.example.config.AmapProperties;
import org.example.dto.NearbyShop;
import org.example.util.ShopCategoryUtil;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;


@Component
public class AmapWebServiceClient {
    private static final String AROUND_SEARCH_PATH = "/place/around";

    private final AmapProperties properties;
    private final HttpClient httpClient;

    public AmapWebServiceClient(AmapProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .build();
    }

    public List<NearbyShop> searchNearbyShops(double longitude,
                                              double latitude,
                                              int radius) {
        return searchNearbyShops(longitude, latitude, radius, properties.getDefaultTypes());
    }

    public List<NearbyShop> searchNearbyFoodShops(double longitude,
                                                  double latitude,
                                                  int radius) {
        return searchNearbyShops(longitude, latitude, radius, properties.getFoodTypes());
    }

    public List<NearbyShop> searchNearbyFoodAndDrinkShops(double longitude,
                                                          double latitude,
                                                          int radius) {
        List<NearbyShop> foodShops = sortByDistance(searchNearbyFoodShops(longitude, latitude, radius));
        List<NearbyShop> drinkShops = sortByDistance(searchNearbyShops(longitude, latitude, radius));
        return mergeBalanced(foodShops, drinkShops);
    }

    public List<NearbyShop> searchNearbyShopsByTypes(double longitude,
                                                     double latitude,
                                                     int radius,
                                                     String types) {
        if (isBlank(types)) {
            throw new IllegalArgumentException("高德店铺分类不能为空");
        }
        return searchNearbyShops(longitude, latitude, radius, types);
    }

    private List<NearbyShop> sortByDistance(List<NearbyShop> shops) {
        return shops.stream()
                .sorted(Comparator.comparing(
                        NearbyShop::distanceMeters,
                        Comparator.nullsLast(Integer::compareTo)
                ))
                .toList();
    }

    static List<NearbyShop> mergeBalanced(List<NearbyShop> first, List<NearbyShop> second) {
        Map<String, NearbyShop> result = new LinkedHashMap<>();
        int maxSize = Math.max(first.size(), second.size());
        for (int index = 0; index < maxSize; index++) {
            if (index < first.size()) {
                putDistinct(result, first.get(index));
            }
            if (index < second.size()) {
                putDistinct(result, second.get(index));
            }
        }
        return new ArrayList<>(result.values());
    }

    private static void putDistinct(Map<String, NearbyShop> result, NearbyShop shop) {
        if (shop == null) {
            return;
        }
        String key = !isBlank(shop.amapId())
                ? shop.amapId()
                : String.join("|", value(shop.name()), value(shop.longitude()), value(shop.latitude()));
        result.putIfAbsent(key, shop);
    }

    private static String value(String value) {
        return value == null ? "" : value;
    }

    private List<NearbyShop> searchNearbyShops(double longitude,
                                               double latitude,
                                               int radius,
                                               String types) {

        if (longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("经度必须在 -180 到 180 之间");
        }
        if (latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("纬度必须在 -90 到 90 之间");
        }
        if (radius < 1 || radius > 50000) {
            throw new IllegalArgumentException("搜索半径必须在 1-50000 米之间");
        }
        if (isBlank(properties.getKey())) {
            throw new IllegalStateException("未配置高德 Web 服务 API Key，请设置 AMAP_WEB_SERVICE_KEY");
        }
        if (properties.getPageSize() < 1 || properties.getPageSize() > 25) {
            throw new IllegalStateException("高德 API 每页数量必须在 1-25 条之间");
        }
        if (properties.getMaxResults() < 1) {
            throw new IllegalStateException("高德 API 最大返回数量必须大于 0");
        }

        String location = String.format(Locale.ROOT, "%.6f,%.6f", longitude, latitude);
        List<NearbyShop> result = new ArrayList<>();
        int pageSize = properties.getPageSize();
        int maxResults = properties.getMaxResults();
        int pageCount = (maxResults + pageSize - 1) / pageSize;

        for (int pageOffset = 0; pageOffset < pageCount && result.size() < maxResults; pageOffset++) {
            int currentPageSize = Math.min(pageSize, maxResults - result.size());
            List<NearbyShop> pageShops = searchNearbyShopsPage(
                    location,
                    radius,
                    properties.getPageNum() + pageOffset,
                    currentPageSize,
                    types
            );
            result.addAll(pageShops);
            if (pageShops.size() < currentPageSize) {
                break;
            }
        }
        return result;
    }

    private List<NearbyShop> searchNearbyShopsPage(String location,
                                                   int radius,
                                                   int pageNum,
                                                   int pageSize,
                                                   String types) {
        URI uri;
        try {
            URIBuilder builder = new URIBuilder(trimTrailingSlash(properties.getBaseUrl()) + AROUND_SEARCH_PATH)
                    .setCharset(StandardCharsets.UTF_8)
                    .addParameter("key", properties.getKey())
                    .addParameter("location", location)
                    .addParameter("radius", String.valueOf(radius))
                    .addParameter("sortrule", "distance")
                    .addParameter("page_num", String.valueOf(pageNum))
                    .addParameter("page_size", String.valueOf(pageSize))
                    .addParameter("show_fields", "business,navi")
                    .addParameter("output", "json")
                    .addParameter("types", types);
            if (!isBlank(properties.getDefaultKeywords())) {
                builder.addParameter("keywords", properties.getDefaultKeywords());
            }
            uri = builder.build();
        } catch (URISyntaxException exception) {
            throw new IllegalStateException("高德 API 请求地址非法", exception);
        }

        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(properties.getRequestTimeoutSeconds()))
                .header("Accept", "application/json")
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            if (response.statusCode() / 100 != 2) {
                throw new IllegalStateException("高德 API HTTP 请求失败，状态码：" + response.statusCode());
            }

            JSONObject root = JSONUtil.parseObj(response.body());
            if (!"1".equals(root.getStr("status"))) {
                String info = root.getStr("info", "未知错误");
                String infoCode = root.getStr("infocode");
                throw new IllegalStateException("高德 API 返回失败：" + info
                        + (isBlank(infoCode) ? "" : "（错误码：" + infoCode + "）"));
            }

            JSONArray pois = root.getJSONArray("pois");
            if (pois == null || pois.isEmpty()) {
                return List.of();
            }
            return pois.toList(JSONObject.class).stream()
                    .map(poi -> {
                        String[] shopLocation = coordinates(poi.getStr("location"));
                        String[] navigationLocation = coordinates(
                                poi.getByPath("navi.entr_location", String.class)
                        );
                        String poiType = poi.getStr("type");
                        return new NearbyShop(
                                poi.getStr("id"),
                                poi.getStr("name"),
                                poiType,
                                ShopCategoryUtil.classify(
                                        poi.getStr("name"), poiType, poi.getStr("typecode")
                                ),
                                poi.getStr("typecode"),
                                poi.getStr("address"),
                                poi.getStr("pname"),
                                poi.getStr("cityname"),
                                poi.getStr("adname"),
                                shopLocation[0],
                                shopLocation[1],
                                poi.getInt("distance", null),
                                poi.getByPath("business.tel", String.class),
                                poi.getByPath("business.business_area", String.class),
                                navigationLocation[0],
                                navigationLocation[1]
                        );
                    })
                    .toList();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("调用高德 API 被中断", exception);
        } catch (IOException exception) {
            throw new IllegalStateException("调用高德 API 失败", exception);
        }
    }

    private static String[] coordinates(String location) {
        if (isBlank(location)) {
            return new String[]{null, null};
        }
        String[] parts = location.split(",", 2);
        if (parts.length != 2) {
            return new String[]{null, null};
        }
        return new String[]{parts[0], parts[1]};
    }

    private static String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
