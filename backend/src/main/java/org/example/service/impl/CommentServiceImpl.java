package org.example.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.repository.AbstractRepository;
import org.example.entity.Article;
import org.example.entity.Comment;
import org.example.entity.User;
import org.example.mapper.ArticleMapper;
import org.example.mapper.CommentMapper;
import org.example.mapper.UserMapper;
import org.example.service.CommentService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class CommentServiceImpl extends AbstractRepository<CommentMapper, Comment>
        implements CommentService {
    private final CommentMapper commentMapper;
    private final ArticleMapper articleMapper;
    private final UserMapper userMapper;

    public CommentServiceImpl(CommentMapper commentMapper,
                              ArticleMapper articleMapper,
                              UserMapper userMapper) {
        this.commentMapper = commentMapper;
        this.articleMapper = articleMapper;
        this.userMapper = userMapper;
    }

    @Override
    public boolean saveBatch(Collection<Comment> entityList, int batchSize) {
        for (Comment comment : entityList) {
            int sure = commentMapper.insert(comment);
            if (sure == 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean saveOrUpdateBatch(Collection<Comment> entityList, int batchSize) {
        for (Comment comment : entityList) {
            boolean sure = saveOrUpdate(comment);
            if (!sure) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean updateBatchById(Collection<Comment> entityList, int batchSize) {
        for (Comment comment : entityList) {
            int sure = commentMapper.updateById(comment);
            if (sure == 0) {
                return false;
            }
        }
        return true;
    }

    @Override
    public BaseMapper<Comment> getBaseMapper() {
        return commentMapper;
    }

    @Override
    public int addComment(Comment comment) {
        if (comment.getArticleId() == null
                || comment.getUserId() == null
                || comment.getContent() == null
                || comment.getContent().trim().isEmpty()) {
            return 0;
        }
        Article article = articleMapper.selectById(comment.getArticleId());
        if (article == null) {
            return 0;
        }
        User user = userMapper.selectById(comment.getUserId());
        if (user == null) {
            return 0;
        }
        comment.setStatus(false);
        int insert = commentMapper.insert(comment);
        if (insert > 0) {
            enrichComment(comment);
        }
        return insert;
    }

    @Override
    public List<Comment> listComments(Long articleId) {
        if (articleId == null || articleId <= 0) {
            return List.of();
        }

        QueryWrapper<Comment> wrapper = new QueryWrapper<>();
        wrapper.eq("article_id", articleId);
        wrapper.eq("status", false);
        wrapper.orderByAsc("published_at");
        return commentMapper.selectList(wrapper).stream()
                .map(this::enrichComment)
                .collect(Collectors.toList());
    }

    @Override
    public boolean deleteComment(Long commentId, Long operatorUserId) {
        if (commentId == null || operatorUserId == null) {
            return false;
        }

        Comment comment = commentMapper.selectById(commentId);
        if (comment == null || Boolean.TRUE.equals(comment.getStatus())) {
            return false;
        }

        Article article = articleMapper.selectById(comment.getArticleId());
        boolean isCommentAuthor = operatorUserId.equals(comment.getUserId());
        boolean isArticleAuthor = article != null && operatorUserId.equals(article.getUserId());
        if (!isCommentAuthor && !isArticleAuthor) {
            return false;
        }

        comment.setStatus(true);
        return commentMapper.updateById(comment) > 0;
    }

    private Comment enrichComment(Comment comment) {
        if (comment == null || comment.getUserId() == null) {
            return comment;
        }
        User user = userMapper.selectById(comment.getUserId());
        if (user != null) {
            comment.setAuthorName(user.getNickname());
            comment.setAuthorAvatar(user.getAvatar());
        }
        return comment;
    }
}
