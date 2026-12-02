package org.example.service;

import com.baomidou.mybatisplus.spring.service.IService;
import org.example.entity.Comment;

import java.util.List;

public interface CommentService extends IService<Comment> {
    int addComment(Comment comment);

    List<Comment> listComments(Long articleId);

    boolean deleteComment(Long commentId, Long operatorUserId);
}
