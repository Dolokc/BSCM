package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("drinks")
public class Drink {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String introduction;
    private Integer status;
}
