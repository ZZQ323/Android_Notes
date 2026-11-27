package com.example.gradecalc;

/**
 * 评分制常量。
 *
 * 为什么不用 switch(R.id.xxx)？AGP 8+ 默认 android.nonFinalResIds=true，
 * R.id.* 不再是编译期常量，switch-case 会直接编译报错，所以全项目一律用 if-else。
 */
public final class GradeScale {

    public static final int SCALE_100 = 0;
    public static final int SCALE_4 = 1;
    public static final int SCALE_5 = 2;

    private GradeScale() {
    }
}
