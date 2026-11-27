package com.example.readtrack;

import android.text.TextUtils;
import android.widget.EditText;

/**
 * 输入框解析的小工具。
 *
 * 为什么抽出来：主页的表单要解析页数，列表页「更新进度」对话框也要解析页数，
 * 两处逻辑一模一样。复制两份的话，以后修一个 bug（比如忘了 trim）就会漏掉另一处。
 * 抽成 static 方法后，谁都能用，而且它不持有任何 Activity 引用，不会造成内存泄漏。
 */
public final class InputUtils {

    private InputUtils() {
        // 工具类不给实例化：所有方法都是 static，new 出来没有任何意义。
    }

    /**
     * 把输入框内容解析成整数；空、全是空格、不是数字，一律返回 null。
     *
     * 返回 null 而不是抛异常，也不是返回 0：
     *   抛异常 → 调用方要写 try/catch，代码变啰嗦；
     *   返回 0 → 「用户没填」和「用户填了 0」就分不出来了，而这两个语义完全不同。
     * 返回包装类型 Integer 正是为了让 null 成为合法返回值（int 不能为 null）。
     *
     * try/catch 包住 parseInt 是必须的：用户输入非数字时 parseInt 会抛
     * NumberFormatException，不接住就是 force close —— 教授反复强调的那个坑。
     *
     * 另一个坑：String.isBlank() 是 API 30 才有的方法，本工程 minSdk 24，
     * 在 API 24~29 的设备上会 NoSuchMethodError。所以一律 trim() + TextUtils.isEmpty()。
     */
    public static Integer parsePages(EditText input) {
        if (input == null) {
            return null;
        }
        String raw = input.getText().toString().trim();
        if (TextUtils.isEmpty(raw)) {
            return null;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
