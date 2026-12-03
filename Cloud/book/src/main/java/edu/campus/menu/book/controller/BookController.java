package edu.campus.menu.book.controller;

import edu.campus.menu.book.Exception.BusinssException;
import edu.campus.menu.book.common.Errorcode;
import edu.campus.menu.book.common.PageResult;
import edu.campus.menu.book.common.Result;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Book;
import edu.campus.menu.book.entity.BookQuery;
import edu.campus.menu.book.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class BookController
{
    private final BookService bookService;

    @GetMapping(bookConstants.path.BOOK_BASE)
     public Result<PageResult<Book>> list(BookQuery query)
    {
        return Result.success(bookService.pageBooks(query));
    }
    @GetMapping(bookConstants.path.BOOK_BASE + "/hot")
    public Result<List<Book>> hot(@RequestParam(defaultValue = "10") int limit) {
        return Result.success(bookService.hotBooks(limit));
    }
    @GetMapping(bookConstants.path.BOOK_BASE+"/{id}")
    public Result<Book> detail(@PathVariable long id)
    {
         Book book=bookService.getDetail(id);
         if(book==null)
         {
             throw new BusinssException(Errorcode.BOOK_NOT_FOUND);
         }
         return Result.success(book);
    }

    /** 后台：分页列表（可按 status 过滤，null 为全部） */
    @GetMapping(bookConstants.path.ADMIN_BOOKS)
    public Result<PageResult<Book>> adminList(BookQuery query) {
        return Result.success(bookService.pageBooksForAdmin(query));
    }

    @PostMapping(bookConstants.path.ADMIN_BOOKS)
    public Result<Book> create(@Valid @RequestBody Book book) {
        return Result.success(bookService.create(book));
    }

    @PutMapping(bookConstants.path.ADMIN_BOOKS + "/{id}")
    public Result<Book> update(@PathVariable Long id, @Valid @RequestBody Book book) {
        return Result.success(bookService.update(id, book));
    }

    @PatchMapping(bookConstants.path.ADMIN_BOOKS + "/{id}/status")
    public Result<Book> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        return Result.success(bookService.changeStatus(id, status));
    }

    @DeleteMapping(bookConstants.path.ADMIN_BOOKS + "/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        bookService.delete(id);
        return Result.success(null);
    }

}
