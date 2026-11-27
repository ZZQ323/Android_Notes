package com.example.gradecalc;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite 帮助类：建表 / 增删查。
 *
 * 前端类比：
 *  - SQLiteOpenHelper ≈ 你在小程序里封装的 wx.setStorage/getStorage 工具模块，
 *    但它是真正的关系型数据库（表 / 行 / 列 / SQL），存在 /data/data/<包名>/databases/ 下。
 *  - onCreate() 只在数据库「第一次」被创建时跑一次（相当于建表迁移脚本）。
 *  - onUpgrade() 在 DB_VERSION 变大时跑（相当于 migration）。
 *
 * 考场提示：这套写法零第三方依赖，不用改 build.gradle，比 Room 更适合 3 小时机考。
 */
public class GradeDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "grade_calc.db";
    private static final int DB_VERSION = 1;
    private static final String TABLE = "grade_records";

    private static final String COL_ID = "id";
    private static final String COL_TS = "ts";
    private static final String COL_NAME = "student_name";
    private static final String COL_COURSE = "course";
    private static final String COL_COURSEWORK = "coursework";
    private static final String COL_MIDTERM = "midterm";
    private static final String COL_FINAL = "final_exam";
    private static final String COL_BONUS = "bonus";
    private static final String COL_TOTAL = "total";
    private static final String COL_GRADE = "grade_label";
    private static final String COL_PASS = "pass_flag";

    public GradeDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE + " ("
                + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT,"
                + COL_TS + " TEXT NOT NULL,"
                + COL_NAME + " TEXT NOT NULL,"
                + COL_COURSE + " TEXT NOT NULL,"
                + COL_COURSEWORK + " REAL NOT NULL,"
                + COL_MIDTERM + " REAL NOT NULL,"
                + COL_FINAL + " REAL NOT NULL,"
                + COL_BONUS + " INTEGER NOT NULL,"
                + COL_TOTAL + " REAL NOT NULL,"
                + COL_GRADE + " TEXT NOT NULL,"
                + COL_PASS + " INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE);
        onCreate(db);
    }

    /** 新增一条记录，返回自增 id。 */
    public long insertRecord(GradeRecord r) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put(COL_TS, r.getTimestamp());
        values.put(COL_NAME, r.getStudentName());
        values.put(COL_COURSE, r.getCourse());
        values.put(COL_COURSEWORK, r.getCoursework());
        values.put(COL_MIDTERM, r.getMidterm());
        values.put(COL_FINAL, r.getFinalExam());
        values.put(COL_BONUS, r.isBonus() ? 1 : 0);
        values.put(COL_TOTAL, r.getTotal());
        values.put(COL_GRADE, r.getGradeLabel());
        values.put(COL_PASS, r.isPass() ? 1 : 0);
        return db.insert(TABLE, null, values);
    }

    /** 查全部，按时间倒序（最新的在最上面）。 */
    public List<GradeRecord> getAllRecords() {
        List<GradeRecord> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE, null, null, null, null, null, COL_ID + " DESC");
        while (cursor.moveToNext()) {
            list.add(new GradeRecord(
                    cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_TS)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_NAME)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_COURSE)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_COURSEWORK)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_MIDTERM)),
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_FINAL)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_BONUS)) == 1,
                    cursor.getDouble(cursor.getColumnIndexOrThrow(COL_TOTAL)),
                    cursor.getString(cursor.getColumnIndexOrThrow(COL_GRADE)),
                    cursor.getInt(cursor.getColumnIndexOrThrow(COL_PASS)) == 1));
        }
        cursor.close();   // Cursor 必须关，否则 Logcat 会报 leak 警告
        return list;
    }

    /** 平均分，没有记录时返回 0。 */
    public double getAverageTotal() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT AVG(" + COL_TOTAL + ") FROM " + TABLE, null);
        double avg = 0.0;
        if (cursor.moveToFirst() && !cursor.isNull(0)) {
            avg = cursor.getDouble(0);
        }
        cursor.close();
        return avg;
    }

    public void deleteRecord(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, COL_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public void deleteAll() {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE, null, null);
    }
}
