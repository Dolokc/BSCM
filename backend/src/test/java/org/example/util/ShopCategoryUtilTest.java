package org.example.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ShopCategoryUtilTest {
    @Test
    void prefersSpecificNameOverBroadAmapType() {
        assertEquals("汉堡", ShopCategoryUtil.classify(
                "某某汉堡店", "餐饮服务;快餐厅;快餐厅", "050300"
        ));
        assertEquals("烤鱼", ShopCategoryUtil.classify(
                "老妈干锅烤鱼", "餐饮服务;中餐厅;中餐厅", "050100"
        ));
    }

    @Test
    void recognizesAmapTypeAndTypecode() {
        assertEquals("川菜", ShopCategoryUtil.classify(
                "江湖菜馆", "餐饮服务;中餐厅;四川菜(川菜)", "050102"
        ));
        assertEquals("咖啡", ShopCategoryUtil.classify(
                "店铺", "餐饮服务;咖啡厅;咖啡厅", "050500"
        ));
    }

    @Test
    void returnsUsefulFallbackForGenericFoodAndUnknownPoi() {
        assertEquals("中餐", ShopCategoryUtil.classify(
                "家常菜馆", "餐饮服务;中餐厅;中餐厅", "050100"
        ));
        assertEquals("其他", ShopCategoryUtil.classify("店铺", "", ""));
    }
}
