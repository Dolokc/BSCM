package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("articles")
public class Article {
    @TableId(type = IdType.AUTO)
    Long id;
    Long userId;
    Long foodId;
    Long drinkId;
    @TableField(exist = false)
    @JsonAlias("barberName")
    String itemName;
    @TableField(exist = false)
    String itemType;
    @TableField(exist = false)
    String authorName;
    @TableField(exist = false)
    String authorAvatar;
    String title;
    String content;
    @TableField(exist = false)
    String image;
    @TableField(exist = false)
    List<String> images;
    LocalDateTime publishedAt;
    LocalDateTime updatedAt;
    boolean status;
}
