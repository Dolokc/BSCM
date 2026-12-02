package org.example.service;

import com.baomidou.mybatisplus.extension.repository.IRepository;
import com.baomidou.mybatisplus.spring.service.IService;
import org.example.dto.NearbyShop;
import org.example.entity.Shop;

import java.util.List;

public interface ShopService extends IService<Shop> {
    List<Shop> listAll();

    Shop findById(Long shopId);

    Shop upsertFromNearby(NearbyShop nearbyShop);
}
