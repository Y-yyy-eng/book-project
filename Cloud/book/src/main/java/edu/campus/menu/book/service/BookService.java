package edu.campus.menu.book.service;

import edu.campus.menu.book.entity.BookQuery;
import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.PageResult;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.mapper.BookMapper;
import edu.campus.menu.book.mapper.CategoryMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BookService {

    private final BookMapper bookMapper;
    private final CategoryMapper categoryMapper;
    private final StockCacheService stockCache;

    /**
     * 分页查询图书
     * */
    public PageResult<Book> pageBooks(BookQuery query) {
        BookQuery q = query == null ? new BookQuery() : query;
        q.setStatus(1);
        long total = bookMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0, q.page(), q.limit(), Collections.emptyList());
        }
        return PageResult.of(total, q.page(), q.limit(), bookMapper.selectPage(q, q.offset(), q.limit()));
    }

    /**
     * 后台分页：保留调用方传入的 status（null 表示全部）
     */
    public PageResult<Book> pageBooksForAdmin(BookQuery query) {
        BookQuery q = query == null ? new BookQuery() : query;
        long total = bookMapper.countPage(q);
        if (total == 0) {
            return PageResult.of(0, q.page(), q.limit(), Collections.emptyList());
        }
        return PageResult.of(total, q.page(), q.limit(), bookMapper.selectPage(q, q.offset(), q.limit()));
    }

    @Cacheable(cacheNames = bookConstants.Cache.BOOK_DETAIL, key = "#id")
    public Book getDetail(Long id) {
        return bookMapper.selectById(id);
    }

    @Cacheable(cacheNames = bookConstants.Cache.BOOK_HOT, key = "#limit")
    public List<Book> hotBooks(int limit) {
        return bookMapper.selectHot(Math.min(Math.max(limit, 1), 50));
    }


    /**
     * Caching 是一个组合注解，用来在一次方法调用上同时声明多个缓存操作
     * 方法执行成功后，清空 BOOK_HOT 这个缓存空间里的所有缓存条目
     * */
    @Caching(evict = {
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_HOT, allEntries = true)
    })
    @Transactional
    public Book create(Book book) {
        assertIsbnUnique(book.getIsbn(), null);
        assertCategoryExists(book.getCategoryId());
        book.setId(null);
        if (book.getStatus() == null) {
            book.setStatus(1);
        }
        if (book.getHot() == null) {
            book.setHot(false);
        }
        if (book.getSales() == null) {
            book.setSales(0);
        }
        if (book.getRating() == null) {
            book.setRating(BigDecimal.ZERO);
        }
        bookMapper.insert(book);
        return bookMapper.selectById(book.getId());
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_DETAIL, key = "#id"),
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_HOT, allEntries = true)
    })
    @Transactional
    public Book update(Long id, Book book) {
        if (bookMapper.selectById(id) == null) {
            throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
        }
        assertIsbnUnique(book.getIsbn(), id);
        assertCategoryExists(book.getCategoryId());
        book.setId(id);
        bookMapper.update(book);
        //库存可能被改，清掉 Redis 预扣缓存，下次下单重新从 DB 装载
        stockCache.evict(id);
        return bookMapper.selectById(id);
    }

    @Caching(evict = {
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_DETAIL, key = "#id"),
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_HOT, allEntries = true)
    })
    @Transactional
    public void delete(Long id) {
        if (bookMapper.selectById(id) == null) {
            throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
        }
        bookMapper.deleteById(id);
        stockCache.evict(id);
    }

    private void assertIsbnUnique(String isbn, Long excludeId) {
        if (isbn == null || isbn.isBlank()) {
            return;
        }
        if (bookMapper.countByIsbn(isbn, excludeId) > 0) {
            throw new BusinssException(Errorcode.ISBN_EXISTS);
        }
    }

    private void assertCategoryExists(Long categoryId) {
        if (categoryId == null || categoryMapper.selectById(categoryId) == null) {
            throw new BusinssException(Errorcode.CATEGORY_NOT_FOUND);
        }
    }

    @Caching(evict={
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_DETAIL, key = "#id"),
            @CacheEvict(cacheNames = bookConstants.Cache.BOOK_HOT, allEntries = true)
            }
    )
   @Transactional
    public Book changeStatus(Long id,Integer status)
    {
        if(status==null ||(status !=0 && status!=1))
        {
            throw  new BusinssException(Errorcode.PARAM_INVALID);
        }
        if(bookMapper.selectById(id)==null)
        {
           throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
        }
        bookMapper.updateStatus(id,status);
        return bookMapper.selectById(id);
    }
}