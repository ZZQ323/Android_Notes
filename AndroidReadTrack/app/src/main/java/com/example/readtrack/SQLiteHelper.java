package com.example.readtrack;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * B1 数据层：SQLite 落库。
 *
 * 【为什么不用 Room】题目明确禁止。Room 要注解处理器（kapt/ksp），
 * 机考现场一旦 Gradle sync 或注解处理报错，整个工程编译不过，一分都拿不到。
 * 裸 SQLiteOpenHelper 没有任何额外依赖，最稳。
 *
 * 【查询风格选择：全部用 rawQuery，不用 query()】（B1-6 要求在类顶部写明理由）
 *   1) B4 要的五个查询里有 COUNT(*)、AVG()、GROUP BY、ORDER BY + LIMIT、LIKE，
 *      rawQuery 可以直接把 SQL 写出来，一眼能看懂在查什么；
 *   2) query() 的七参数重载**没有 LIMIT**，只能塞进 orderBy 字符串里 hack，很难看；
 *   3) 统一一种风格，避免「一半 query 一半 rawQuery」导致 Cursor 处理方式不一致。
 *   代价：rawQuery 的 SQL 要自己写，所以**必须**全部用 ? 占位符，绝不能拼接用户输入。
 *
 * 前端类比：这个类相当于后端的 Repository / DAO 层。
 * Activity 只管界面，不写 SQL；SQL 全部集中在这一个文件里。
 */
public class SQLiteHelper extends SQLiteOpenHelper {

    // 库名 / 版本 / 表名 / 列名全部写成常量。
    // 理由：列名拼错一个字母，getColumnIndexOrThrow 会直接抛异常，
    // 而写成常量后拼错会「编译不过」—— 编译期报错永远比运行期崩溃便宜。
    public static final String DB_NAME = "readtrack.db";
    public static final int DB_VERSION = 1;
    public static final String TABLE = "books";

    public static final String COL_ID = "id";
    public static final String COL_TITLE = "title";
    public static final String COL_TOTAL_PAGES = "totalPages";
    public static final String COL_READ_PAGES = "readPages";
    public static final String COL_RATING = "rating";
    public static final String COL_CATEGORY = "category";
    public static final String COL_FINISHED = "finished";
    public static final String COL_NOTE = "note";
    public static final String COL_CREATED_AT = "createdAt";

    /**
     * 这个构造函数不能省 —— 你原来那份代码就是因为缺了它编译不过。
     *
     * SQLiteOpenHelper 没有无参构造，子类必须自己写一个，把四样东西交给 super：
     *   context  用来定位数据库文件（App 的私有目录，不需要存储权限）
     *   name     库文件名
     *   factory  游标工厂，传 null 就是用默认的
     *   version  版本号，**改了这个数字系统才会去调 onUpgrade**
     */
    public SQLiteHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    /**
     * 只在「数据库文件第一次被创建」时调用一次。装了 App 之后就一直存在，
     * 改了这里的建表语句，老设备上是**不会**重新执行的 —— 这是最常踩的坑。
     * 调试时想让它重跑，要么卸载重装 App，要么把 DB_VERSION 加 1。
     */
    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE books ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "title TEXT NOT NULL, "
                + "totalPages INTEGER NOT NULL, "
                + "readPages INTEGER NOT NULL, "
                + "rating INTEGER NOT NULL DEFAULT 0, "
                + "category TEXT NOT NULL, "
                + "finished INTEGER NOT NULL DEFAULT 0, "
                + "note TEXT, "
                + "createdAt INTEGER NOT NULL)");

        // 【B1-2 要求说明：title 为什么选普通索引而不是 UNIQUE 唯一约束】
        // 唯一约束会让「同一本书录入两次」直接抛 SQLiteConstraintException，
        // 而这是合法场景：读完一遍再读一遍、或者买了两本。
        // 加唯一约束就得额外写异常处理，还得决定冲突时是覆盖还是报错，
        // 机考时间不够处理这些。普通索引同样能加速 B4 的 LIKE / ORDER BY 查询，
        // 又不限制数据，所以选它。
        db.execSQL("CREATE INDEX idx_books_title ON books (title)");
    }

    /**
     * 只有 DB_VERSION 变大时才会被调用。
     *
     * 「删表重建」会**清空用户所有数据**，真实项目绝对不能这么干 ——
     * 正确做法是写 ALTER TABLE 增量迁移，或者用 Migration 对象一步步升级
     * （1→2、2→3、1→3 都要有对应路径）。
     * 这里这么写只是因为本练习只有一个版本，且题目允许（但要求写注释说明）。
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS books");
        onCreate(db);
    }

    // ==================== 增 ====================

    /**
     * 新增一条，返回新记录的自增 id（失败返回 -1）。
     *
     * 用 ContentValues 而不是拼 INSERT 语句：ContentValues 是「列名 → 值」的字典，
     * 由系统负责转义和绑定，天然没有 SQL 注入问题。
     * 前端类比：相当于把对象交给 ORM 去 insert，而不是自己拼 SQL 字符串。
     */
    public long insertBook(Book book) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE, null, toContentValues(book));
    }

    /**
     * 把刚删掉的那条**原样写回**，连原来的 id 一起 —— B3 的「删除后撤销」靠它。
     *
     * 为什么不能直接调 insertBook？因为那样会分配一个新 id，
     * 「撤销」就变成「新增了一条长得一样的记录」，语义不对。
     */
    public long restoreBook(Book book) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = toContentValues(book);
        values.put(COL_ID, book.getId());
        return db.insert(TABLE, null, values);
    }

    private ContentValues toContentValues(Book book) {
        ContentValues values = new ContentValues();
        values.put(COL_TITLE, book.getTitle());
        values.put(COL_TOTAL_PAGES, book.getTotalPages());
        values.put(COL_READ_PAGES, book.getReadPages());
        values.put(COL_RATING, book.getRating());
        values.put(COL_CATEGORY, book.getCategory().name());
        // SQLite 没有布尔类型，boolean 一律存 0/1，读出来再转回去。
        values.put(COL_FINISHED, book.isFinished() ? 1 : 0);
        values.put(COL_NOTE, book.getNote());
        values.put(COL_CREATED_AT,
                book.getCreatedAt() > 0 ? book.getCreatedAt() : System.currentTimeMillis());
        return values;
    }

    // ==================== 删 ====================

    /**
     * 按 id 删一条，返回受影响行数。
     *
     * 注意 selectionArgs 只能是 String[]，所以 long 型 id 必须 String.valueOf 转一下 ——
     * 这是 B1 的坑点之一，直接传数字编译不过。
     */
    public int deleteBookById(long id) {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE, "id = ?", new String[]{String.valueOf(id)});
    }

    /** 清空全表（B5 的「清空全部数据」）。返回删掉的行数。 */
    public int deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        return db.delete(TABLE, null, null);
    }

    // ==================== 改 ====================

    /**
     * 按 id 更新「已读页数」和「是否读完」（B1-4 要求的更新方法）。
     * 只 put 要改的列，其余列不会被碰到 —— 这和前端 PATCH 语义一致。
     */
    public int updateProgress(long id, int readPages, boolean finished) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_READ_PAGES, readPages);
        values.put(COL_FINISHED, finished ? 1 : 0);
        return db.update(TABLE, values, "id = ?", new String[]{String.valueOf(id)});
    }

    // ==================== 查：多行 ====================

    /** 查全部，按录入时间倒序（最新的在最上面）。 */
    public List<Book> queryAll() {
        return queryBooks("SELECT * FROM books ORDER BY createdAt DESC", null);
    }

    /**
     * B4-5 模糊查询：书名包含关键词。
     *
     * 关键点：SQL 里写的是 LIKE ?，**通配符 % 加在参数上，不加在 SQL 里**。
     * 这样关键词永远是被绑定的参数，用户输入什么都不可能被当成 SQL 执行。
     * "%" + keyword + "%" 表示「包含」；只要前缀匹配就写 keyword + "%"。
     */
    public List<Book> searchByTitle(String keyword) {
        String pattern = "%" + keyword + "%";
        return queryBooks("SELECT * FROM books WHERE title LIKE ? ORDER BY createdAt DESC",
                new String[]{pattern});
    }

    /**
     * B4-4：还没读完的书，按进度从高到低，最多取 limit 条（主页「继续阅读」区用）。
     *
     * 两个要点：
     *   1) progress 是派生量、没有存进表里，所以排序时直接用 SQL 表达式现算，
     *      不需要先把所有数据捞到 Java 里再排序（题目明确禁止在 Java 里自己算）。
     *   2) LIMIT 也用 ? 绑定，取几条由调用方决定，同样不拼进 SQL。
     *      顺带说明：query() 的七参数重载根本没有 LIMIT 这一项，这正是选 rawQuery 的理由之一。
     * totalPages > 0 是为了防止除零。
     */
    public List<Book> queryUnfinishedOrderByProgress(int limit) {
        return queryBooks("SELECT * FROM books WHERE finished = 0 AND totalPages > 0 "
                        + "ORDER BY (readPages * 100 / totalPages) DESC LIMIT ?",
                new String[]{String.valueOf(limit)});
    }

    /**
     * 所有「返回多行 Book」的查询都走这一个私有方法。
     *
     * Cursor 必须在 finally 里关闭（B1-7）：Cursor 持有数据库连接和 native 内存，
     * 不关会泄漏，量大了直接抛 "Cursor finalized without prior close" 或者 ANR。
     * 前端类比：相当于 fetch 之后一定要释放响应流，不能开着不管。
     */
    private List<Book> queryBooks(String sql, String[] selectionArgs) {
        List<Book> result = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(sql, selectionArgs);
            while (cursor.moveToNext()) {
                result.add(bookFromCursor(cursor));
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return result;
    }

    /**
     * 把 Cursor 当前行映射成 Book。
     *
     * 用 getColumnIndexOrThrow(列名) 而不是写死下标 cursor.getString(2)：
     * 列的顺序一旦因为改 SQL 而变化，写死下标会静默读到错的列，
     * 而 getColumnIndexOrThrow 会立刻抛异常告诉你列名不存在。
     */
    private Book bookFromCursor(Cursor cursor) {
        Book book = new Book();
        book.setId(cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)));
        book.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)));
        book.setTotalPages(cursor.getInt(cursor.getColumnIndexOrThrow(COL_TOTAL_PAGES)));
        book.setReadPages(cursor.getInt(cursor.getColumnIndexOrThrow(COL_READ_PAGES)));
        book.setRating(cursor.getInt(cursor.getColumnIndexOrThrow(COL_RATING)));
        book.setCategory(BookTypeEnum.fromName(
                cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY))));
        book.setFinished(cursor.getInt(cursor.getColumnIndexOrThrow(COL_FINISHED)) == 1);
        book.setNote(cursor.getString(cursor.getColumnIndexOrThrow(COL_NOTE)));
        book.setCreatedAt(cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)));
        return book;
    }

    // ==================== 查：单值统计（B4-1 / B4-2） ====================

    /**
     * 单值查询和多行查询的处理方式**不一样**，别用同一套模板硬套（题目明确要求）：
     *   多行 → while (cursor.moveToNext())
     *   单值 → if (cursor.moveToFirst()) 然后读第 0 列
     * 聚合函数 COUNT(*) / AVG(...) 的结果列没有名字，所以用下标 0 取，
     * 或者在 SQL 里写 AS 别名再用 getColumnIndexOrThrow。
     */
    public int countAll() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT COUNT(*) FROM books", null);
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
            return 0;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    /**
     * 平均评分。
     * 空表时 AVG(...) 返回的是 SQL NULL 而不是 0，
     * 直接 getDouble 会拿到 0.0 但语义上应该区分，所以先 isNull 判一下。
     */
    public double averageRating() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery("SELECT AVG(rating) FROM books", null);
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                return cursor.getDouble(0);
            }
            return 0.0;
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
    }

    // ==================== 查：分组统计（B4-3） ====================

    /**
     * 每个分类各有多少本。
     *
     * GROUP BY 之后，SELECT 里只能出现「分组列」和「聚合函数」，
     * 写别的列（比如 title）在标准 SQL 里是错的 —— SQLite 会随便给你一行的值，非常坑。
     *
     * 注意：GROUP BY 只会返回**实际存在数据**的分类。
     * 界面上要求「四个分类各一行」，所以补 0 的活儿在 Activity 里做，不在 SQL 里做。
     */
    public List<CategoryCount> countByCategory() {
        List<CategoryCount> result = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = null;
        try {
            cursor = db.rawQuery(
                    "SELECT category, COUNT(*) AS total FROM books GROUP BY category", null);
            while (cursor.moveToNext()) {
                String name = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
                int total = cursor.getInt(cursor.getColumnIndexOrThrow("total"));
                result.add(new CategoryCount(BookTypeEnum.fromName(name), total));
            }
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return result;
    }
}
