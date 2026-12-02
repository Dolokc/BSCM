package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.example.entity.UserShopFavorite;

import java.util.List;

@Mapper
public interface UserShopFavoriteMapper extends BaseMapper<UserShopFavorite> {
    default List<UserShopFavorite> selectByUserId(Long userId) {
        return selectList(Wrappers.<UserShopFavorite>lambdaQuery()
                .eq(UserShopFavorite::getUserId, userId)
                .orderByDesc(UserShopFavorite::getCreatedAt));
    }

    default UserShopFavorite selectByUserAndShop(Long userId, Long shopId) {
        return selectOne(Wrappers.<UserShopFavorite>lambdaQuery()
                .eq(UserShopFavorite::getUserId, userId)
                .eq(UserShopFavorite::getShopId, shopId));
    }
}
