# Assignment 04 实施总结

## ✅ 已完成的工作

### 1. 基础设施配置
- ✅ 添加 INTERNET 权限到 AndroidManifest.xml
- ✅ 配置 API Key 注入机制（local.properties → BuildConfig）
- ✅ 添加 org.json 测试依赖
- ✅ 启用 BuildConfig 生成

### 2. MVI 架构扩展
- ✅ 新增 4 个 Intent：FetchHealthSuggestion, SetLlmSuggestion, SetLlmLoading, SetLlmError
- ✅ 扩展 MainState：添加 llmSuggestion, isLoadingSuggestion, llmError 字段
- ✅ 扩展 MainReducer：处理新的 LLM 相关 Intent
- ✅ 保持单向数据流：Intent → Reducer → State → View

### 3. LLM 服务实现
- ✅ 创建 LlmService.java（纯 Java，可测试）
- ✅ 使用 HttpURLConnection（零依赖）
- ✅ OpenAI 兼容格式（POST /chat/completions）
- ✅ 异步调用：ExecutorService + Handler
- ✅ 支持自定义 API Key、Base URL、Model

### 4. UI 集成
- ✅ 添加 AI 建议卡片（cardAiSuggestion）
- ✅ 添加"获取 AI 健康建议"按钮
- ✅ 添加加载指示器（ProgressBar + TextView）
- ✅ 添加建议文本显示区
- ✅ 添加错误提示区
- ✅ 同时更新竖屏和横屏布局

### 5. 多语言支持
- ✅ 英文字符串资源（values/strings.xml）
- ✅ 中文字符串资源（values-zh/strings.xml）
- ✅ 自动检测系统语言
- ✅ LLM 根据语言返回对应建议

### 6. 测试
- ✅ 创建 LlmServiceTest.java（单元测试）
- ✅ 测试 Prompt 构建（英文/中文）
- ✅ 测试响应解析（有效/无效 JSON）

### 7. 文档
- ✅ 创建 README_ASSIGNMENT04.md（完整使用说明）
- ✅ 在 local.properties 添加配置注释

## 📁 文件清单

### 新增文件（2个）
1. `app/src/main/java/com/example/bmi_mvi/LlmService.java` - LLM API 服务
2. `app/src/test/java/com/example/bmi_mvi/LlmServiceTest.java` - 单元测试

### 修改文件（11个）
1. `app/src/main/AndroidManifest.xml` - 添加 INTERNET 权限
2. `app/src/main/java/com/example/bmi_mvi/Intent.java` - 新增 4 个 Intent
3. `app/src/main/java/com/example/bmi_mvi/MainState.java` - 新增 3 个状态字段
4. `app/src/main/java/com/example/bmi_mvi/MainReducer.java` - 处理新 Intent
5. `app/src/main/java/com/example/bmi_mvi/MainActivity.java` - 集成 LLM 调用
6. `app/src/main/res/layout/activity_main.xml` - 添加 AI 建议卡片
7. `app/src/main/res/layout-land/activity_main.xml` - 横屏布局
8. `app/src/main/res/values/strings.xml` - 英文字符串
9. `app/src/main/res/values-zh/strings.xml` - 中文字符串
10. `app/build.gradle` - BuildConfig 配置
11. `local.properties` - API Key 占位符

## 🔧 下一步操作

### 1. 配置 API Key
编辑 `local.properties`：
```properties
llm.api.key=sk-your-actual-api-key-here
```

获取 API Key：
- 访问 https://help.aliyun.com/zh/model-studio/use-qwen-by-calling-api
- 注册阿里云账号并开通百炼服务
- 在控制台获取 API Key

### 2. 构建项目
```bash
cd /mnt/d/ProjectStore/Android-Work/60209978_ZhanQuanZhuang_Assignment04/BMI-MVI
./gradlew clean assembleDebug
```

### 3. 运行测试
```bash
./gradlew test
```

### 4. 功能测试
1. 安装 APK 到设备/模拟器
2. 输入身高、体重、年龄、性别
3. 点击"计算 BMI"
4. 点击"获取 AI 健康建议"
5. 验证：
   - 加载动画显示
   - AI 建议正确显示
   - 中英文切换正常
   - 错误处理正常

### 5. 提交代码
```bash
# 确保 local.properties 在 .gitignore 中
# 或者只提交代码，不提交真实 API Key
git add .
git commit -m "Assignment 04: Add LLM health suggestion feature"
```

## 🎯 作业要求对照

| 要求 | 状态 | 说明 |
|------|------|------|
| Send BMI scores to LLM | ✅ | 发送 BMI、年龄、性别、分类 |
| Show health suggestions in Report UI | ✅ | AI 建议卡片显示在结果下方 |
| Mind the chosen language | ✅ | 自动检测语言，LLM 返回对应语言 |
| Choose one arch (MVP/MVVM/MVI) | ✅ | 选择 MVI，完整实现 |

## 🏗️ 架构说明

**MVI 模式**：
```
User Action → Intent → Reducer → State → View
                ↑                        ↓
                └─── LLM Response ───────┘
```

**优势**：
- 单向数据流，易于理解和调试
- 状态不可变，易于测试
- 所有 UI 更新通过 State 驱动
- LLM 异步调用不破坏架构

## ⚠️ 注意事项

1. **API Key 安全**：不要将真实 API Key 提交到 Git
2. **网络权限**：已添加 INTERNET 权限
3. **异步调用**：使用 ExecutorService 避免阻塞主线程
4. **错误处理**：完善的错误提示（无 Key、网络错误、未计算 BMI）
5. **多语言**：Prompt 使用英文分类名，避免 LLM 被本地化文本混淆

## 📊 代码质量

- ✅ TDD 流程：先写测试，再实现功能
- ✅ 纯 Java 实现：LlmService 无 Android 依赖，易于测试
- ✅ 零额外依赖：使用 HttpURLConnection 和 org.json（Android 自带）
- ✅ 完整注释：所有关键方法都有 JavaDoc
- ✅ 错误处理：完善的异常捕获和用户提示

## 🚀 可选增强（如果需要）

1. **缓存建议**：避免重复调用 API
2. **流式输出**：实时显示 AI 回复
3. **历史记录**：保存过去的建议
4. **离线模式**：无网络时显示本地建议
5. **多个 LLM 提供商**：支持切换 API

这些是可选的，当前实现已满足作业要求。
