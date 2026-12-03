package edu.campus.menu.book.controller;

import edu.campus.menu.book.common.Result;
import edu.campus.menu.book.common.bookConstants;
import edu.campus.menu.book.entity.Category;
import edu.campus.menu.book.service.CategoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /** 前台：启用中的分类列表 */
    @GetMapping(bookConstants.path.CATEGORY_BASE)
    public Result<List<Category>> list() {
        return Result.success(categoryService.listEnabled());
    }

    /** 后台：全部分类（含停用） */
    @GetMapping(bookConstants.path.ADMIN_CATEGORIES)
    public Result<List<Category>> listAll() {
        return Result.success(categoryService.listAll());
    }

    @PostMapping(bookConstants.path.ADMIN_CATEGORIES)
    public Result<Category> create(@Valid @RequestBody Category category) {
        return Result.success(categoryService.create(category));
    }

    @PutMapping(bookConstants.path.ADMIN_CATEGORIES + "/{id}")
    public Result<Category> update(@PathVariable Long id, @Valid @RequestBody Category category) {
        return Result.success(categoryService.update(id, category));
    }

    @DeleteMapping(bookConstants.path.ADMIN_CATEGORIES + "/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        categoryService.delete(id);
        return Result.success(null);
    }
}
