package org.example.service;

import com.baomidou.mybatisplus.spring.service.IService;
import org.example.entity.Article;

import java.util.List;

public interface ArticleService extends IService<Article> {
    int addNote(Article article);

    int deleteNote(Article article);

    List<Article> listNotes();
}
