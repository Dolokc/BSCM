package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("shops")
public class Shop {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String amapId;
    private String name;
    private String type;
    private String category;
    private String typecode;
    private String address;
    private String province;
    private String city;
    private String district;
    private String longitude;
    private String latitude;
    private String telephone;
    private String businessArea;
    private String navigationLongitude;
    private String navigationLatitude;
    private String coverImage;
    private java.time.LocalDateTime updatedAt;
}
