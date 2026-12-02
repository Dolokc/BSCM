package org.example.service.impl;

import com.baomidou.mybatisplus.extension.repository.AbstractRepository;
import org.example.dto.NearbyShop;
import org.example.entity.Shop;
import org.example.mapper.ShopMapper;
import org.example.service.ShopService;
import org.example.util.ShopCategoryUtil;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

@Service
public class ShopServiceImpl extends AbstractRepository<ShopMapper, Shop> implements ShopService {
    private final ShopMapper mapper;

    public ShopServiceImpl(ShopMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public ShopMapper getBaseMapper() {
        return mapper;
    }

    @Override
    public List<Shop> listAll() {
        return mapper.selectAllShops();
    }

    @Override
    public Shop findById(Long shopId) {
        Shop shop = mapper.selectById(shopId);
        if (shop == null) {
            return null;
        }
        return shop;
    }

    @Override
    public Shop upsertFromNearby(NearbyShop nearbyShop) {
        if (nearbyShop == null || isBlank(nearbyShop.amapId())) {
            throw new IllegalArgumentException("高德店铺ID不能为空");
        }

        Shop shop = mapper.selectByAmapId(nearbyShop.amapId());
        if (shop == null) {
            shop = new Shop();
            shop.setAmapId(nearbyShop.amapId());
        }
        shop.setName(nearbyShop.name());
        shop.setType(nearbyShop.type());
        shop.setCategory(ShopCategoryUtil.classify(
                nearbyShop.name(), nearbyShop.type(), nearbyShop.typecode()
        ));
        shop.setTypecode(nearbyShop.typecode());
        shop.setAddress(nearbyShop.address());
        shop.setProvince(nearbyShop.province());
        shop.setCity(nearbyShop.city());
        shop.setDistrict(nearbyShop.district());
        shop.setLongitude(nearbyShop.longitude());
        shop.setLatitude(nearbyShop.latitude());
        shop.setTelephone(nearbyShop.telephone());
        shop.setBusinessArea(nearbyShop.businessArea());
        shop.setNavigationLongitude(nearbyShop.navigationLongitude());
        shop.setNavigationLatitude(nearbyShop.navigationLatitude());

        if (shop.getId() == null) {
            mapper.insert(shop);
        } else {
            mapper.updateById(shop);
        }
        return shop;
    }

    @Override
    public boolean saveBatch(Collection<Shop> entityList, int batchSize) {
        return entityList.stream().allMatch(entity -> mapper.insert(entity) > 0);
    }

    @Override
    public boolean saveOrUpdateBatch(Collection<Shop> entityList, int batchSize) {
        return entityList.stream().allMatch(this::saveOrUpdate);
    }

    @Override
    public boolean updateBatchById(Collection<Shop> entityList, int batchSize) {
        return entityList.stream().allMatch(entity -> mapper.updateById(entity) > 0);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
