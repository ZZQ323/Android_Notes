package com.example.gradecalc;

/**
 * 数据模型（POJO）：一条总评记录。
 *
 * 前端类比：这就是你写给后端接口的 TypeScript interface / 小程序里 page.data 的一个对象。
 * Android 里没有响应式，改了字段 UI 不会自动变——必须自己 setText() 或 notifyDataSetChanged()。
 */
public class GradeRecord {

    private long id;              // SQLite 自增主键，新记录传 0
    private String timestamp;     // yyyy-MM-dd HH:mm
    private String studentName;
    private String course;
    private double coursework;    // 平时分 0-100，权重 30%
    private double midterm;       // 期中 0-100，权重 30%
    private double finalExam;     // 期末 0-100，权重 40%
    private boolean bonus;        // 课外加分 +5
    private double total;         // 计算结果
    private String gradeLabel;    // A / B / 4.0 ...
    private boolean pass;

    public GradeRecord(String timestamp, String studentName, String course,
                       double coursework, double midterm, double finalExam,
                       boolean bonus, double total, String gradeLabel, boolean pass) {
        this(0L, timestamp, studentName, course, coursework, midterm, finalExam,
                bonus, total, gradeLabel, pass);
    }

    public GradeRecord(long id, String timestamp, String studentName, String course,
                       double coursework, double midterm, double finalExam,
                       boolean bonus, double total, String gradeLabel, boolean pass) {
        this.id = id;
        this.timestamp = timestamp;
        this.studentName = studentName;
        this.course = course;
        this.coursework = coursework;
        this.midterm = midterm;
        this.finalExam = finalExam;
        this.bonus = bonus;
        this.total = total;
        this.gradeLabel = gradeLabel;
        this.pass = pass;
    }

    /** 纯业务逻辑：三项加权 + 加分，上限 100。放进模型类，Activity 里就只剩 UI 代码。 */
    public static double computeTotal(double coursework, double midterm, double finalExam, boolean bonus) {
        double total = coursework * 0.30 + midterm * 0.30 + finalExam * 0.40;
        if (bonus) {
            total += 5.0;
        }
        return Math.min(100.0, total);
    }

    /** 按评分制把百分制总分换算成等级标签。 */
    public static String computeGradeLabel(double total, int scaleMode) {
        int rank;
        if (total >= 85) {
            rank = 0;
        } else if (total >= 75) {
            rank = 1;
        } else if (total >= 65) {
            rank = 2;
        } else if (total >= 55) {
            rank = 3;
        } else {
            rank = 4;
        }
        if (scaleMode == GradeScale.SCALE_4) {
            return new String[]{"4.0", "3.0", "2.0", "1.0", "0.0"}[rank];
        }
        if (scaleMode == GradeScale.SCALE_5) {
            return new String[]{"5.0", "4.0", "3.0", "2.0", "0.0"}[rank];
        }
        return new String[]{"A", "B", "C", "D", "F"}[rank];
    }

    public static boolean isPass(double total) {
        return total >= 55.0;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getTimestamp() { return timestamp; }
    public String getStudentName() { return studentName; }
    public String getCourse() { return course; }
    public double getCoursework() { return coursework; }
    public double getMidterm() { return midterm; }
    public double getFinalExam() { return finalExam; }
    public boolean isBonus() { return bonus; }
    public double getTotal() { return total; }
    public String getGradeLabel() { return gradeLabel; }
    public boolean isPass() { return pass; }
}
