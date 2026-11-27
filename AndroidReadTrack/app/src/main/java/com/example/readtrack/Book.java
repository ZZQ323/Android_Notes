package com.example.readtrack;

/**
 * 一条阅读记录，字段与 books 表一一对应（题目 §1.1）。
 *
 * 为什么要单独一个模型类，而不是直接把 Cursor 传到处处？
 * Cursor 是「数据库游标」，它一关闭就不能再读；而且它是数据库层的概念，
 * 泄漏到 Adapter / Activity 里，以后想换成 Room 或者网络数据就得改一大片。
 * 把一行数据读成一个普通 Java 对象（这一步叫「映射」），上层就只认 Book，不认 Cursor。
 * 前端类比：这一步相当于把接口返回的 JSON 转成前端的实体对象再往组件里传。
 */
public class Book {

    /** 自增主键。新记录还没入库时是 0。 */
    private long id;
    private String title = "";
    private int totalPages;
    private int readPages;

    /** 评分存整数星数（1~5）。RatingBar 给的是 float，入库前四舍五入。 */
    private int rating;

    private BookTypeEnum category = BookTypeEnum.TECH;

    /** SQLite 没有布尔类型，库里存 0/1，对象里用 boolean。 */
    private boolean finished;

    private String note = "";

    /** 记录时间，存 System.currentTimeMillis()。题目明确说不需要日期选择控件。 */
    private long createdAt;

    public Book() {
    }

    /**
     * progress 是「派生量」：不入库，用时算（题目 §1.1 原话）。
     * 为什么不存？因为存了就有两份真相，改了 readPages 忘了改 progress 就会不一致。
     * totalPages <= 0 时返回 0，防除零崩溃 —— 数据库里的数据也可能被人手改坏。
     */
    public int getProgress() {
        if (totalPages <= 0) {
            return 0;
        }
        return readPages * 100 / totalPages;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public int getReadPages() {
        return readPages;
    }

    public void setReadPages(int readPages) {
        this.readPages = readPages;
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = rating;
    }

    public BookTypeEnum getCategory() {
        return category;
    }

    public void setCategory(BookTypeEnum category) {
        this.category = category;
    }

    public boolean isFinished() {
        return finished;
    }

    public void setFinished(boolean finished) {
        this.finished = finished;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}
