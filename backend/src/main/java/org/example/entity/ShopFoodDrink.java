package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("shop_food_drink")
public class ShopFoodDrink {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long shopId;
    private Long foodId;
    private Long drinkId;
}
