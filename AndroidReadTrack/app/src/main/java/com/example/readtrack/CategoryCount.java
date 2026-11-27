package com.example.readtrack;

/**
 * GROUP BY 查询的一行结果：某个分类 + 该分类下有多少本。
 *
 * 这种「查询结果不是完整实体，只有两三个聚合列」的情况，
 * 不要硬塞回 Book 里（Book 没有 count 这个字段），单独开一个小类最清楚。
 * 前端类比：接口返回的 { category: 'TECH', total: 3 } 这种统计 DTO。
 */
public class CategoryCount {

    private final BookTypeEnum category;
    private final int count;

    public CategoryCount(BookTypeEnum category, int count) {
        this.category = category;
        this.count = count;
    }

    public BookTypeEnum getCategory() {
        return category;
    }

    public int getCount() {
        return count;
    }
}
