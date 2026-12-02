package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.example.entity.ShopFoodDrink;

import java.util.List;

@Mapper
public interface ShopFoodDrinkMapper extends BaseMapper<ShopFoodDrink> {
    default List<ShopFoodDrink> selectByShopId(Long shopId) {
        return selectList(Wrappers.<ShopFoodDrink>lambdaQuery().eq(ShopFoodDrink::getShopId, shopId));
    }

    default ShopFoodDrink selectByItem(String type, Long itemId) {
        if ("drink".equalsIgnoreCase(type)) {
            return selectOne(Wrappers.<ShopFoodDrink>lambdaQuery().eq(ShopFoodDrink::getDrinkId, itemId));
        }
        return selectOne(Wrappers.<ShopFoodDrink>lambdaQuery().eq(ShopFoodDrink::getFoodId, itemId));
    }
}
