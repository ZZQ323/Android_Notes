# AndroidReadTrack — 进度 / 框架 / 阅读指南

> **用途声明（先看这一条）**
> 这份文档和整个 `AndroidReadTrack` 工程，都是**考前理解与自测用**的练习材料。
> 按 EE5415 机考规则，考场内只允许：课堂幻灯片 + **自己在 Canvas 交过的作业** + 上网查 API 文档。
> `AndroidReadTrack` 没有交过 Canvas，**不属于允许材料**；本文档同理。
> 它现在的价值是：让你在考前把"一个完整 App 的骨架长什么样"看明白，
> 考场上靠理解从零写，而不是靠翻。

最后更新：2026-11-28（机考当天早上）

---

## 一、进度

### 1.1 已验证的状态（下面所有数字都是 2026-11-28 当场重跑的，不是记忆）

| 项目 | 命令 | 结果 |
|---|---|---|
| 编译 | `gradlew.bat assembleDebug` | `BUILD SUCCESSFUL`，exit 0 |
| A 段验收 | `python ..\AndroidExam\check_acceptance.py <proj> --stage A` | `PASS=21 FAIL=0 MISS=0 WARN=0` |
| B 段验收 | 同上 `--stage B` | `PASS=27 FAIL=0 MISS=0 WARN=0` |
| G 段（全局） | 同上 `--stage G` | `PASS=3 FAIL=0 MISS=0 WARN=1` |
| 双语条目数 | 解析两个 `strings.xml` | `values=90` / `values-zh=90`（必须完全相等，否则系统会静默回落英文） |

G 段那唯一的 WARN 是 **G-4 viewBinding**：工程用的是 `findViewById`，没开 viewBinding。
WARN 不计入 `RESULT`，`RESULT: FAIL=0` 是干净的。

A5-1（`<activity>` 数量 ≥ 3）在 A 段单独跑时是 FAIL 的，因为 `BookListActivity` 属于 B 段。
B 段补上之后，A 段也一并变成 21/0。**这是唯一一处"A 段的红灯要靠 B 段来消"的依赖。**

### 1.2 **没有**验证的部分（这一条比上面所有 PASS 都重要）

**这份代码一次都没有在模拟器或真机上跑过。**
`check_acceptance.py` 是静态脚本，读的是源码文本；`assembleDebug` 只证明能编译。
两者都**看不出运行期行为**：布局在屏幕上是不是挤成一团、点按钮有没有反应、
旋转之后值有没有真的回来、中文界面有没有残留英文 —— 全靠下面这 6 条手工检查。

| # | 操作 | 期望 |
|---|---|---|
| 1 | 填一本书 → 保存 → 进「我的书架」 | 列表里有它；顶部总数 +1、平均分正确；返回主页后「继续阅读」里出现它 |
| 2 | 长按列表某一行 | 弹出 3 项上下文菜单；「更新进度」填一个大于总页数的数字 → **被 Toast 拦住，不写库** |
| 3 | 长按 → 删除 → 确认 → 点 Snackbar 的「撤销」 | **原来那一行原样回来，id 不变**（不是新增一条重复的） |
| 4 | 把记录全删光 | 列表区消失，「还没有记录」提示出现 |
| 5 | `Ctrl+F11` 旋转 | 表单内容和计数器都还在；横屏是左右分栏；**四个分类在横屏下仍然互斥** |
| 6 | 系统语言切到中文 | 界面无残留英文；右上角溢出菜单里 4 项都在（这一条同时验证主题修复生效） |

第 5 条的"横屏互斥"和第 6 条的"菜单可见"都是**静默失败**型考点：不报错，只是行为不对，
不真的转一次屏幕、不真切一次语言，永远发现不了。

### 1.3 本次会话额外做的事：`.gitignore`

仓库根目录之前**没有** `.gitignore`，而 `master` 分支**一个提交都没有** —— 也就是说
`git add .` 会一次性吞掉全部编译产物。现在补上了根级规则：

| | 文件数 | 体积 |
|---|---|---|
| 补之前（工作区全部内容） | 3584 | 261.7 MB |
| 补之后（`git ls-files -o --exclude-standard`） | **368** | **74.8 MB** |
| 被拦掉 | 3216 | 186.9 MB |

拦掉的是：`build/` 154.8 MB / 2980 文件、`.gradle/` 7.7 MB、`.idea/` 0.4 MB、
`*.apk` 23.9 MB / 4 个、6 份 `local.properties`、1 个 `__pycache__`。
留下的 74.8 MB 里，**71.8 MB 是 16 个课件 PDF**（`EE5415_.../Crouse` 与 `/labs`）——
这是唯一还能再瘦身的地方，`.gitignore` 末尾有现成的两行注释可以取消。
`gradle-wrapper.jar`（7 个，共 0.3 MB）**故意不拦**，少了它别人 clone 下来跑不了 `gradlew`。

因为还没有任何提交，**不需要** `git rm --cached`；`.gitignore` 单独就够了。

---

## 二、框架

### 2.1 三层结构（读代码前先记住这张图）

```
        ┌──────────────────────────────────────────────────┐
界面层   │ MainActivity   BookListActivity   AdviceActivity │
        │ （表单+校验）   （列表+统计+菜单）   （只读展示）    │
        └───────┬────────────────┬─────────────────────────┘
                │ setData(List)  │
        ┌───────▼────────┐       │
列表层   │  BookAdapter   │       │      ← 只跟 RecyclerView 打交道
        │  + ViewHolder  │       │        不认识数据库
        └───────┬────────┘       │
                │                │
        ┌───────▼────────────────▼─────────────────────────┐
数据层   │              SQLiteHelper                       │
        │  insert/queryAll/searchByTitle/updateProgress     │
        │  deleteBookById/restoreBook/deleteAll             │
        │  countAll/averageRating/countByCategory           │
        └───────────────────────┬──────────────────────────┘
                                │
                          readtrack.db  (table: books)

  贯穿三层的小工具：
    Book / BookTypeEnum / CategoryCount  ← 纯数据，不含逻辑（Book.getProgress() 除外）
    InputUtils.parsePages(EditText)      ← 唯一的"把输入框变成 Integer"的地方
```

**依赖是单向的**：界面层认识数据层和列表层，列表层只认识 `Book`，数据层谁也不认识。
所以以后想把 SQLite 换成 Room，只动 `SQLiteHelper`；想换列表控件，只动 `BookAdapter`。
这条性质在机考里没什么用（你不会现场换架构），但在**读代码**时非常有用：
看到一个类，只要知道它在哪一层，就能预判它允许 import 什么、不允许 import 什么。

### 2.2 文件地图（行数为实测）

**数据层与模型**

| 文件 | 行 | 职责 |
|---|---|---|
| `SQLiteHelper.java` | 306 | 建表、建索引、全部 SQL。**所有查询一律用 `rawQuery`**，理由写在类顶注释 |
| `Book.java` | 92 | 一行记录 = 一个对象。`getProgress()` 里挡了 `totalPages <= 0` 的除零 |
| `BookTypeEnum.java` | 52 | 四个分类 + `fromName()`（查不到回落 TECH，不抛异常）+ `labelRes()` |
| `CategoryCount.java` | 22 | `GROUP BY` 的结果行。聚合行不是 Book，所以单独一个类 |
| `InputUtils.java` | 43 | `parsePages()`：空/非数字返回 `null`（不是 0，0 是合法页数） |

**界面层**

| 文件 | 行 | 职责 |
|---|---|---|
| `MainActivity.java` | 494 | 表单、校验、旋转保存/恢复、存库、继续阅读、跳两个页面、自己的菜单 |
| `BookListActivity.java` | 406 | RecyclerView、统计、搜索、详情对话框、上下文菜单、删除+撤销 |
| `AdviceActivity.java` | 84 | 只读展示页，`getIntent()` 取 4 个 extra，按枚举 switch 出建议文案 |
| `BookAdapter.java` | 157 | `Adapter` + 内部 `ViewHolder`；`setData()` 里 clear+addAll+`notifyDataSetChanged()` |

**资源**

| 文件 | 行 | 说明 |
|---|---|---|
| `res/layout/activity_main.xml` | 299 | 竖屏主页 |
| `res/layout-land/activity_main.xml` | 287 | 横屏主页，**文件名必须与竖屏一致，id 必须逐一对应** |
| `res/layout/activity_book_list.xml` | 82 | 书架：统计 + RecyclerView(`0dp`+`weight=1`) + 空提示 |
| `res/layout/item_book.xml` | 79 | 列表行：标题/评分/分类/进度文字/进度条 |
| `res/layout/dialog_update_progress.xml` | 33 | `setView()` 用的自定义对话框布局 |
| `res/layout/dialog_search.xml` | 24 | 同上，搜索框 |
| `res/layout/item_continue_reading.xml` | 20 | 主页动态 `addView` 的行 |
| `res/layout/activity_advice.xml` | 49 | 建议页 |
| `res/values/strings.xml` | 116 | 90 条，**没有任何硬编码中文/英文字面量** |
| `res/values-zh/strings.xml` | 115 | 90 条，名字/顺序/占位符必须与上面一一对应 |
| `res/menu/menu_main.xml` | 36 | 主页 4 项，1 个 `ifRoom` + 3 个 `never` |
| `res/menu/menu_book_list.xml` | 27 | 书架 3 项 |
| `res/menu/menu_book_context.xml` | 24 | 长按 3 项 |
| `AndroidManifest.xml` | 41 | 3 个 `<activity>`；**没有锁方向、没有声明自己处理配置变更** |

可以不看的：`res/drawable/ic_launcher_*`、`res/mipmap-*`、`res/xml/backup_rules.xml`、
`res/xml/data_extraction_rules.xml`、`keepRules/`、`res/values/question.xml`（空的遗留文件，可直接删）。

### 2.3 三条主数据流（把这三条走通，整个工程就通了）

**① 存一本书**
```
btn_save 点击
 → validateForm()            5 条规则按顺序返回第一个错误（FormError 带 asDialog 标志）
 → showFeedback(error)       Toast 还是 AlertDialog 由 asDialog 决定
 → buildBookFromForm()       控件 → Book 对象（trim、Math.round(rating)、System.currentTimeMillis()）
 → helper.insertBook(book)   返回新行 id；< 0 就是失败，Toast 后 return
 → savedCount++ / refreshContinueReading()
 → Snackbar「已保存」+ 撤销    撤销 = deleteBookById(newId) + clearForm() + savedCount--
```

**② 看书架**
```
主页 btn_shelf → startActivity(BookListActivity)
 → onCreate: setContentView → new SQLiteHelper → findViewById ×5
             → setLayoutManager(LinearLayoutManager)   ← 少了这句列表全白且不报错
             → new BookAdapter(this, this) → setAdapter
             → registerForContextMenu(recyclerView)    ← 上下文菜单三件套之一
             → if (savedInstanceState != null) 取回 searchKeyword
 → onResume: reload()                                  ← 不是 onCreate！
             reload = 查库(全部/按关键词) → adapter.setData → 切空提示 → refreshStats()
 → onDestroy: helper.close()
```

**③ 更新进度 / 删除**
```
长按某行 → BookAdapter 给 itemView 设过 setOnCreateContextMenuListener
 → onCreateContextMenu(menu, v, info)   getChildAdapterPosition(v) 反查行号存进 contextMenuPosition
                                        （RecyclerView 不是 AdapterView，没有 AdapterContextMenuInfo）
 → onContextItemSelected(item)          adapter.getItemAt(pos)，null 就交给 super
                                        分支一律 if/else（AGP 8+ 不能 switch(item.getItemId())）
 → 更新：inflate 对话框 → 点确定 → applyProgressUpdate()
         InputUtils.parsePages → 校验 null/<0/>totalPages → updateProgress → **同步改内存里的 Book** → reload
 → 删除：confirmDelete（二次确认）→ deleteNow → Snackbar 撤销 = helper.restoreBook(book)
         撤销能原样回来，靠的是删前那个 Book 对象还在内存里、还带着原 id
```

### 2.4 函数拆分约定（`MainActivity` 为什么拆成这样）

拆分的唯一标准是：**这段代码有没有可能被第二个地方调用，或者有没有独立的失败原因。**

| 函数 | 为什么单独拆出来 |
|---|---|
| `validateForm()` → `FormError` | 校验规则会加会改；返回值只描述"错在哪"，不决定"怎么显示" |
| `showFeedback(FormError)` | 显示方式（Toast / Dialog）和校验规则分开改 |
| `buildBookFromForm()` | "控件 → 对象"是纯转换，出错只可能是控件读法，与数据库无关 |
| `clearForm()` | 保存成功后、撤销后都要清，两个调用点 |
| `restoreState(Bundle)` | 和 `onSaveInstanceState` 成对出现，key 必须一一对应，放一起好核对 |
| `refreshContinueReading()` | `onResume` 和保存/撤销之后都要刷，三个调用点 |
| `startAdvice(...)` | 通往 `AdviceActivity` 的**唯一出口**，4 个 `putExtra` 只写一遍 |
| `selectedCategory()` / `checkCategory()` | 一对反向映射：控件 → 枚举、枚举 → 控件 |
| `InputUtils.parsePages()` | `MainActivity`、`BookListActivity` 都要"把输入框变成 Integer"，必须共用 |

`BookListActivity` 里同理：`reload()` 是唯一刷新入口，`refreshStats()` / `buildCategoryStats()`
各管一块统计，`confirmDelete()` 和 `deleteNow()` 分开是因为"确认"和"执行"是两件事，
撤销逻辑挂在 `deleteNow` 上而不是 `confirmDelete` 上。

---

## 三、阅读建议指南

### 3.1 按剩余时间选路线

**路线 A：只有 20 分钟（最低限度）**
1. `res/values/strings.xml`（3 分钟）—— 通读一遍 90 条 key 名，你就知道这个 App 有哪些界面元素。
   这是**信息密度最高**的一个文件，比读 Java 快得多。
2. `res/layout/activity_main.xml`（5 分钟）—— 你说布局本质和 H5 差不多，那就只看不熟悉的两点：
   `layout_weight` + `0dp` 的配合、`RadioGroup` 的直接子级要求。
3. `SQLiteHelper.java`（7 分钟）—— 只看 `onCreate()` 的建表语句和任意一个 `query*` 方法，
   理解"Cursor → List<Book> → 关掉 Cursor"这个固定套路。
4. `MainActivity.java` 的 `onSaveInstanceState` + `restoreState`（5 分钟）—— 成对读，核对 key。

**路线 B：有 60 分钟（推荐）**
路线 A + 按下面顺序读完剩下四个文件：
5. `Book.java` / `BookTypeEnum.java` / `InputUtils.java`（5 分钟，都很短）
6. `BookAdapter.java`（10 分钟）—— 重点看 `ViewHolder` 为什么缓存 `findViewById`、
   `onCreateViewHolder` 的 `attachToRoot=false`、`setData()` 为什么必须 `notifyDataSetChanged()`
7. `BookListActivity.java`（15 分钟）—— 按 2.3 的②③两条流对着读
8. `res/layout-land/activity_main.xml` + 三个 `res/menu/*.xml`（10 分钟）

**路线 C：完整通读**
路线 B + `MainActivity.java` 全文（494 行）+ `AdviceActivity.java` + `AndroidManifest.xml` +
`themes.xml`（含 `values-night`）+ `values-zh/strings.xml` 对照 `values/strings.xml`。
再往外：`EE5415_.../exam/Android前端类比手册.md`（1859 行，你唯一能合法带进考场的材料）。

### 3.2 每个文件"看什么、跳过什么"

| 文件 | 看什么 | 可以跳过 |
|---|---|---|
| `SQLiteHelper` | 建表 SQL、`?` 占位符 + `selectionArgs`、Cursor 的 try/finally | 9 个 `COL_*` 常量的逐一罗列 |
| `BookAdapter` | `onBindViewHolder` 里三件事：`bind` + 单击 + 长按 | 进度条配色的 `applyProgressColor()` |
| `BookListActivity` | `onCreate` 的 5 步装配、`reload()`、上下文菜单三件套 | `buildCategoryStats()` 的 `EnumMap` 补 0 细节 |
| `MainActivity` | `validateForm` 的 5 条顺序、`onSaveInstanceState`/`restoreState`、`startAdvice` | `updateLastAdviceText` 这类纯文案刷新 |
| `layout/activity_main` | 容器选择理由（ScrollView / ConstraintLayout chain / TableLayout） | 每个 `padding`、`textSize` 的具体数值 |
| `layout-land/activity_main` | **只看头注释**：文件名规则 + id 必须一致 + RadioGroup 的坑 | 具体控件排布（和竖屏重复） |
| `strings.xml` | 带 `%1$s`/`%2$d` 的条目（`formatted="false"` 的原因） | 纯文案条目 |
| `AndroidManifest` | 3 个 `<activity>`、`exported` 的取值 | `dataExtractionRules` 等模板属性 |

### 3.3 三个"编译器抓不到、验收脚本也抓不到"的坑（读代码时专门找它们）

1. **主题里的 `NoActionBar`**
   `Theme.Material3.DayNight.NoActionBar`（AS 新建工程的默认值）下，`onCreateOptionsMenu`
   **照样被调用**，但界面上没有地方画菜单 —— 不报错，菜单就是永远不出现。
   本工程两个 `themes.xml`（`values` 和 `values-night`）都已改成 `Theme.Material3.DayNight`。
   `values-night` 必须同步改，否则一切到深色模式菜单又消失。
   **连带后果**：有了 ActionBar 之后，模板自带的 `EdgeToEdge.enable` + 手工 insets padding
   会把状态栏高度算两次，顶部出现一条空白 —— 所以 `MainActivity.onCreate` 里那两块已删掉。

2. **`RadioGroup` 只登记直接子级**
   把 `RadioButton` 套进一层内部 `LinearLayout` 再放进 `RadioGroup`，互斥会静默失效、
   `getCheckedRadioButtonId()` 返回 −1。横屏那份布局踩过这个坑，已改成竖排 4 个直接子级。

3. **占位符漏填是静默的**
   `Toast.makeText(ctx, R.string.msg_restored, ...)` 编译通过、运行不崩，
   屏幕上原样显示 `Restored %1$s`。带占位符的字符串**必须** `getString(id, args)`。
   全工程已 grep 过一遍 `makeText|setText|setTitle|setMessage` + `R.string.`，13 处全部合规。

另外两个高频但已处理好的点，读到时留意一下即可：
`switch (R.id.xxx)` / `switch (item.getItemId())` 在 AGP 8+ 编译不过（`nonFinalResIds=true`），
本工程一律 if/else；`switch (枚举)` 是合法的，`BookTypeEnum.labelRes()` 和 `AdviceActivity` 就是这么写的。
`String.isBlank()` 要 API 30，本工程 `minSdk 24`，所以用 `trim()` + `TextUtils.isEmpty()`。

### 3.4 读完自测（不看代码回答）

1. `onSaveInstanceState` 为什么必须重写**一个 Bundle 参数**的版本？两个参数的那个什么时候才被调用？
2. 书架页为什么在 `onResume` 里查库，不在 `onCreate` 里？
3. `adapter.setData(list)` 里如果去掉 `notifyDataSetChanged()`，屏幕会怎样？会报错吗？
4. 删除后点"撤销"，为什么回来的是**同一条记录**而不是新增一条？
5. `queryUnfinishedOrderByProgress(int limit)` 为什么用 `rawQuery` 而不是 `query()`？
6. 横屏布局文件叫什么名字、放在哪个目录？如果里面少写一个 `android:id`，什么时候才会崩？
7. `GROUP BY category` 只返回三个分类时，第四个分类的"0"是在哪一层补上去的？

答不上来的，就回到 2.3 对应的数据流里去读那一段。

---

## 附：本次会话的改动清单（便于你核对"哪些是我写的、哪些是你写的"）

**新增 Java（5）**：`Book`、`CategoryCount`、`InputUtils`、`BookAdapter`、`BookListActivity`
**重写 Java（2）**：`SQLiteHelper`（原文件类名是 `SQLOperator`、建表语句未闭合、缺构造函数，编译不过）、
`BookTypeEnum`（四个枚举值 **未改**，只加了 `fromName()` 和 `labelRes()`）
**改动 Java（1）**：`MainActivity`（删 EdgeToEdge/insets；加 `SQLiteHelper`、继续阅读、`startAdvice`、菜单）
**未改**：`AdviceActivity`
**新增 res（10）**：`activity_book_list`、`item_book`、`item_continue_reading`、`dialog_update_progress`、
`dialog_search`、`layout-land/activity_main`、`menu_main`、`menu_book_list`、`menu_book_context`、`values-zh/strings`
**改动 res（6）**：`values/strings`（44 → 90 条）、`values/colors`（加三档进度色）、
`values/themes` + `values-night/themes`（去 `NoActionBar`）、`layout/activity_main`（插入「继续阅读」块）、
`AndroidManifest`（注册 `BookListActivity`）
**未动**：`app/build.gradle`、`gradle/libs.versions.toml`
（`RecyclerView` 通过 `libs.material` 传递依赖解析得到，构建成功已证明）、`check_acceptance.py`（只读，从未修改）
