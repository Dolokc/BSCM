package org.example.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.example.entity.Drink;

@Mapper
public interface DrinkMapper extends BaseMapper<Drink> {
}
