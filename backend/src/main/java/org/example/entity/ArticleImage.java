package org.example.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("article_images")
public class ArticleImage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long articleId;
    private String imageUrl;
    private Integer sortOrder;
    private LocalDateTime createdAt;
}
