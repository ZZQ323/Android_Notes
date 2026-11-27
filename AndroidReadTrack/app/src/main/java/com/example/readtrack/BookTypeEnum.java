package com.example.readtrack;

/**
 * 书籍分类。四个枚举值保持工程原有设定（TECH / NOVEL / ART / PROGRAMMING）。
 *
 * 用枚举而不是直接用 String 的好处：拼错编译期就报错，而 "TEHC" 这种字符串
 * 要等到运行时才发现，而且数据库里已经存进脏数据了。
 */
public enum BookTypeEnum {
    TECH,
    NOVEL,
    ART,
    PROGRAMMING;

    /**
     * 字符串 → 枚举。
     *
     * 为什么不直接用 BookTypeEnum.valueOf(name)？
     * 因为 valueOf 遇到不认识的值会抛 IllegalArgumentException。
     * 数据库里的 category 列是 TEXT，可能被旧版本 App 写过别的值、可能为 null，
     * 一旦抛异常整个列表页就白屏。自己遍历一遍，认不出来就回落到 TECH。
     */
    public static BookTypeEnum fromName(String name) {
        if (name != null) {
            for (BookTypeEnum value : values()) {
                if (value.name().equals(name)) {
                    return value;
                }
            }
        }
        return TECH;
    }

    /**
     * 分类在界面上显示的文字。
     *
     * 返回的是「字符串资源 id」而不是字符串本身 —— 这样切系统语言时，
     * values-zh/strings.xml 里的中文分类名会自动生效（B5 本地化要求）。
     * 注意这里 switch 的对象是枚举，枚举常量是编译期常量，合法；
     * 但 switch (R.id.xxx) 在 AGP 8+ 编译不过，别混。
     */
    public int labelRes() {
        switch (this) {
            case NOVEL:
                return R.string.category_novel;
            case ART:
                return R.string.category_art;
            case PROGRAMMING:
                return R.string.category_programming;
            case TECH:
            default:
                return R.string.category_tech;
        }
    }
}
