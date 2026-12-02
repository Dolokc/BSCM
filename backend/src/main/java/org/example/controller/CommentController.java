package org.example.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.example.dto.Result;
import org.example.entity.Article;
import org.example.entity.Comment;
import org.example.security.JwtAuthenticationInterceptor;
import org.example.service.ArticleService;
import org.example.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;

@RestController
@RequestMapping("/api/comment")
public class CommentController {
    @Autowired
    private CommentService commentService;

    @Autowired
    private ArticleService articleService;

    @PutMapping("/send")
    public Result sendNote(@RequestBody Article article, HttpServletRequest request){
        article.setUserId(currentUserId(request));
        int sure = articleService.addNote(article);
        if (sure == 0) {
            return Result.fail("笔记发送失败");
        }
        return Result.ok(article);
    }

    @DeleteMapping("/delete")
    public Result deleteNote(@RequestBody Article article, HttpServletRequest request) {
        article.setUserId(currentUserId(request));
        int sure = articleService.deleteNote(article);
        if (sure == 0) {
            return Result.fail("笔记删除失败");
        }
        return Result.ok();
    }

    @PostMapping("/comment")
    public Result sendComment(@RequestBody Comment comment, HttpServletRequest request) {
        comment.setUserId(currentUserId(request));
        int sure = commentService.addComment(comment);
        if (sure == 0) {
            return Result.fail("评论发送失败");
        }
        return Result.ok(comment);
    }

    @DeleteMapping("/comment/{commentId}")
    public Result deleteComment(@PathVariable Long commentId, HttpServletRequest request) {
        boolean deleted = commentService.deleteComment(commentId, currentUserId(request));
        if (!deleted) {
            return Result.fail("无权删除该评论，或评论不存在");
        }
        return Result.ok();
    }

    @GetMapping("/list")
    public Result listNotes() {
        return Result.ok(articleService.listNotes());
    }

    @GetMapping("/{articleId}/comments")
    public Result listComments(@PathVariable Long articleId) {
        return Result.ok(commentService.listComments(articleId));
    }

    private Long currentUserId(HttpServletRequest request) {
        return (Long) request.getAttribute(JwtAuthenticationInterceptor.USER_ID_ATTRIBUTE);
    }
}
