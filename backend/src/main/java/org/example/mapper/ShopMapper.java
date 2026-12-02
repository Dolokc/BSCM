package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.example.entity.Shop;

import java.util.List;

@Mapper
public interface ShopMapper extends BaseMapper<Shop> {
    default List<Shop> selectAllShops() {
        return selectList(Wrappers.<Shop>lambdaQuery()
                .orderByAsc(Shop::getId));
    }

    default Shop selectByAmapId(String amapId) {
        return selectOne(Wrappers.<Shop>lambdaQuery().eq(Shop::getAmapId, amapId));
    }
}
