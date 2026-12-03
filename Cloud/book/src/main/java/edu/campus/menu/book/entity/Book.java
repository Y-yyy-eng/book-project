package edu.campus.menu.book.entity;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Book {

    private Long id;

    @NotBlank(message = "书名不能为空")
    @Size(max = 200, message = "书名过长")
    private String title;

    @NotBlank(message = "作者不能为空")
    @Size(max = 100, message = "作者过长")
    private String author;

    @NotBlank(message = "ISBN不能为空")
    @Size(max = 32, message = "ISBN过长")
    private String isbn;

    @NotNull(message = "分类不能为空")
    private Long categoryId;

    private String categoryName;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能为负")
    private BigDecimal price;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负")
    private Integer stock;

    //封面url
    private String cover;

    private String publisher;
    private Integer pages;
    //简介
    private String description;
    //评分
    private BigDecimal rating;
    private Integer sales;

    private Boolean hot;
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}