package edu.campus.menu.book.service;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Category;
import edu.campus.menu.book.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryMapper categoryMapper;

    @Cacheable(cacheNames = bookConstants.Cache.CATEGORY_LIST, key = "'enabled'")
    public List<Category> listEnabled() {
        return categoryMapper.selectEnabled();
    }

    public List<Category> listAll() {
        return categoryMapper.selectAll();
    }

    @CacheEvict(cacheNames = bookConstants.Cache.CATEGORY_LIST, allEntries = true)
    @Transactional
    public Category create(Category category) {
        if (categoryMapper.countByName(category.getName(), null) > 0) {
            throw new BusinssException(Errorcode.CATEGORY_NAME_EXISTS);
        }
        category.setId(null);
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        if (category.getSortOrder() == null) {
            category.setSortOrder(0);
        }
        categoryMapper.insert(category);
        return categoryMapper.selectById(category.getId());
    }

    @CacheEvict(cacheNames = bookConstants.Cache.CATEGORY_LIST, allEntries = true)
    @Transactional
    public Category update(Long id, Category category) {
        if (categoryMapper.selectById(id) == null) {
            throw new BusinssException(Errorcode.CATEGORY_NOT_FOUND);
        }
        if (categoryMapper.countByName(category.getName(), id) > 0) {
            throw new BusinssException(Errorcode.CATEGORY_NAME_EXISTS);
        }
        category.setId(id);
        categoryMapper.update(category);
        return categoryMapper.selectById(id);
    }

    @CacheEvict(cacheNames = bookConstants.Cache.CATEGORY_LIST, allEntries = true)
    @Transactional
    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BusinssException(Errorcode.CATEGORY_NOT_FOUND);
        }
        if (categoryMapper.countBooks(id) > 0) {
            throw new BusinssException(Errorcode.CATEGORY_HAS_BOOKS);
        }
        categoryMapper.deleteById(id);
    }
}