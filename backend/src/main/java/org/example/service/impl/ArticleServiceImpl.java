package org.example.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.repository.AbstractRepository;
import org.example.entity.Article;
import org.example.entity.ArticleImage;
import org.example.entity.Drink;
import org.example.entity.Food;
import org.example.entity.User;
import org.example.mapper.ArticleImageMapper;
import org.example.mapper.ArticleMapper;
import org.example.mapper.DrinkMapper;
import org.example.mapper.FoodMapper;
import org.example.mapper.UserMapper;
import org.example.service.ArticleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ArticleServiceImpl extends AbstractRepository<ArticleMapper, Article> implements ArticleService {
    private static final int MAX_ARTICLE_IMAGES = 9;
    private final ArticleMapper articleMapper;
    private final ArticleImageMapper articleImageMapper;
    private final UserMapper userMapper;
    private final FoodMapper foodMapper;
    private final DrinkMapper drinkMapper;

    public ArticleServiceImpl(ArticleMapper articleMapper, ArticleImageMapper articleImageMapper,
                              UserMapper userMapper, FoodMapper foodMapper, DrinkMapper drinkMapper) {
        this.articleMapper = articleMapper;
        this.articleImageMapper = articleImageMapper;
        this.userMapper = userMapper;
        this.foodMapper = foodMapper;
        this.drinkMapper = drinkMapper;
    }

    @Override
    public boolean saveBatch(Collection<Article> entityList, int batchSize) {
        for (Article article : entityList) if (articleMapper.insert(article) == 0) return false;
        return true;
    }

    @Override
    public boolean saveOrUpdateBatch(Collection<Article> entityList, int batchSize) {
        for (Article article : entityList) if (!saveOrUpdate(article)) return false;
        return true;
    }

    @Override
    public boolean updateBatchById(Collection<Article> entityList, int batchSize) {
        for (Article article : entityList) if (articleMapper.updateById(article) == 0) return false;
        return true;
    }

    @Override
    public BaseMapper<Article> getBaseMapper() { return articleMapper; }

    @Override
    @Transactional
    public int addNote(Article article) {
        if (article == null || article.getUserId() == null || article.getTitle() == null
                || article.getContent() == null || article.getItemName() == null
                || (article.getImages() == null && article.getImage() == null)) return 0;

        String title = article.getTitle().trim();
        String content = article.getContent().trim();
        String itemName = article.getItemName().trim();
        List<String> images = normalizeImages(article);
        if (title.isEmpty() || content.isEmpty() || itemName.isEmpty() || images.isEmpty()
                || images.size() > MAX_ARTICLE_IMAGES || title.length() > 200
                || content.length() > 5000 || itemName.length() > 64) return 0;
        if (userMapper.selectById(article.getUserId()) == null) return 0;

        Food food = null;
        Drink drink = null;
        if ("drink".equalsIgnoreCase(article.getItemType())) drink = findDrink(itemName);
        else if ("food".equalsIgnoreCase(article.getItemType())) food = findFood(itemName);
        else {
            food = findFood(itemName);
            if (food == null) drink = findDrink(itemName);
        }
        if (food == null && drink == null) {
            if ("drink".equalsIgnoreCase(article.getItemType())) {
                drink = createDrink(itemName);
            } else {
                food = createFood(itemName);
            }
        }

        article.setTitle(title);
        article.setContent(content);
        article.setItemName(itemName);
        article.setImages(images);
        article.setImage(images.get(0));
        article.setFoodId(food == null ? null : food.getId());
        article.setDrinkId(drink == null ? null : drink.getId());
        article.setStatus(false);
        int inserted = articleMapper.insert(article);
        if (inserted > 0) {
            for (int index = 0; index < images.size(); index++) {
                ArticleImage image = new ArticleImage();
                image.setArticleId(article.getId());
                image.setImageUrl(images.get(index));
                image.setSortOrder(index);
                if (articleImageMapper.insert(image) == 0) {
                    articleMapper.deleteById(article.getId());
                    return 0;
                }
            }
            enrichArticle(article);
        }
        return inserted;
    }

    @Override
    public int deleteNote(Article article) {
        if (article == null || article.getId() == null || article.getUserId() == null) return 0;
        Article old = articleMapper.selectById(article.getId());
        if (old == null || !article.getUserId().equals(old.getUserId())) return 0;
        return articleMapper.deleteById(article.getId());
    }

    @Override
    public List<Article> listNotes() {
        QueryWrapper<Article> wrapper = new QueryWrapper<>();
        wrapper.eq("status", false).orderByDesc("published_at");
        return articleMapper.selectList(wrapper).stream().map(this::enrichArticle).collect(Collectors.toList());
    }

    private Article enrichArticle(Article article) {
        if (article == null) return null;
        User user = article.getUserId() == null ? null : userMapper.selectById(article.getUserId());
        if (user != null) {
            article.setAuthorName(user.getNickname());
            article.setAuthorAvatar(user.getAvatar());
        }
        if (article.getFoodId() != null) {
            Food food = foodMapper.selectById(article.getFoodId());
            if (food != null) { article.setItemName(food.getName()); article.setItemType("food"); }
        } else if (article.getDrinkId() != null) {
            Drink drink = drinkMapper.selectById(article.getDrinkId());
            if (drink != null) { article.setItemName(drink.getName()); article.setItemType("drink"); }
        }
        QueryWrapper<ArticleImage> imageWrapper = new QueryWrapper<>();
        imageWrapper.eq("article_id", article.getId()).orderByAsc("sort_order").orderByAsc("id");
        List<String> images = articleImageMapper.selectList(imageWrapper).stream().map(ArticleImage::getImageUrl)
                .filter(value -> value != null && !value.isBlank()).collect(Collectors.toList());
        if (!images.isEmpty()) { article.setImages(images); article.setImage(images.get(0)); }
        else if (article.getImage() != null && !article.getImage().isBlank()) article.setImages(List.of(article.getImage()));
        return article;
    }

    private Food findFood(String name) { return foodMapper.selectOne(new QueryWrapper<Food>().eq("name", name)); }
    private Drink findDrink(String name) { return drinkMapper.selectOne(new QueryWrapper<Drink>().eq("name", name)); }

    private Food createFood(String name) {
        Food food = new Food();
        food.setName(name);
        food.setStatus(1);
        foodMapper.insert(food);
        return food;
    }

    private Drink createDrink(String name) {
        Drink drink = new Drink();
        drink.setName(name);
        drink.setStatus(1);
        drinkMapper.insert(drink);
        return drink;
    }

    private List<String> normalizeImages(Article article) {
        List<String> source = article.getImages();
        if (source == null || source.isEmpty()) source = article.getImage() == null ? List.of() : List.of(article.getImage());
        return source.stream().filter(value -> value != null).map(String::trim).filter(value -> !value.isEmpty())
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
