# BMI Calculator - Assignment 04 Enhancement

## 新增功能：LLM AI 健康建议

### 功能描述
- 计算 BMI 后，显示"获取 AI 健康建议"按钮
- 点击按钮调用阿里云 Qwen API，发送 BMI、年龄、性别信息
- 根据当前语言（中文/英文）返回对应语言的健康建议
- 支持加载状态和错误提示

### 架构选择：MVI (Model-View-Intent)

**数据流**：
```
User Action → Intent → Reducer → State → View Render
                ↑                              ↓
                └──── LLM Response (async) ────┘
```

**新增组件**：
- `LlmService.java` - LLM API 调用服务
- `Intent.FetchHealthSuggestion` - 获取建议意图
- `Intent.SetLlmSuggestion` - 设置建议结果
- `Intent.SetLlmLoading` - 设置加载状态
- `Intent.SetLlmError` - 设置错误信息
- `MainState.llmSuggestion` - AI 建议文本
- `MainState.isLoadingSuggestion` - 加载状态
- `MainState.llmError` - 错误信息

### API Key 配置

编辑 `local.properties` 文件：

```properties
# 必填：你的 API Key
llm.api.key=sk-your-api-key-here

# 可选：自定义 Base URL（默认阿里云北京）
# llm.base.url=https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1

# 可选：自定义模型（默认 qwen-plus）
# llm.model=qwen-plus
```

**获取 API Key**：
1. 访问 https://help.aliyun.com/zh/model-studio/use-qwen-by-calling-api
2. 注册阿里云账号并开通百炼服务
3. 在控制台获取 API Key

### 技术实现

**网络请求**：
- 使用 `HttpURLConnection`（零依赖）
- 异步调用：`ExecutorService` + `Handler`
- OpenAI 兼容格式：POST `/chat/completions`

**语言检测**：
```java
String language = Locale.getDefault().getLanguage();
// "zh" → 中文回复
// "en" → 英文回复
```

**Prompt 构建**：
- 包含 BMI 值、年龄、性别、分类
- 根据语言设置回复语言指令
- 区分成人/儿童建议

### 测试

运行单元测试：
```bash
./gradlew test
```

测试覆盖：
- `LlmServiceTest` - Prompt 构建、响应解析
- `BmiCalculatorTest` - BMI 计算逻辑（已有）

### UI 变更

**新增视图**：
- `cardAiSuggestion` - AI 建议卡片
- `btnGetAiSuggestion` - 获取建议按钮
- `progressAiLoading` - 加载指示器
- `textAiSuggestion` - 建议文本
- `textAiError` - 错误提示

**布局文件**：
- `layout/activity_main.xml` - 竖屏
- `layout-land/activity_main.xml` - 横屏

### 权限

`AndroidManifest.xml` 已添加：
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

### 构建配置

`app/build.gradle` 变更：
- 从 `local.properties` 读取 API 配置
- 生成 `BuildConfig.LLM_API_KEY`、`BuildConfig.LLM_BASE_URL`、`BuildConfig.LLM_MODEL`
- 添加 `org.json:json` 测试依赖

### 使用流程

1. 输入身高、体重、年龄、性别
2. 点击"计算 BMI"
3. 查看 BMI 结果和分类
4. 点击"获取 AI 健康建议"
5. 等待 AI 分析（显示加载动画）
6. 查看个性化健康建议

### 错误处理

- **API Key 未配置**：显示"AI 建议不可用：未配置 API Key"
- **网络错误**：显示"获取 AI 建议失败，请检查网络后重试"
- **未计算 BMI**：显示"请先计算您的 BMI"

### 多语言支持

- 英文模式：LLM 返回英文建议
- 中文模式：LLM 返回中文建议
- 自动检测系统语言

### 文件清单

**新增**：
- `app/src/main/java/com/example/bmi_mvi/LlmService.java`
- `app/src/test/java/com/example/bmi_mvi/LlmServiceTest.java`

**修改**：
- `app/src/main/java/com/example/bmi_mvi/Intent.java`
- `app/src/main/java/com/example/bmi_mvi/MainState.java`
- `app/src/main/java/com/example/bmi_mvi/MainReducer.java`
- `app/src/main/java/com/example/bmi_mvi/MainActivity.java`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/layout/activity_main.xml`
- `app/src/main/res/layout-land/activity_main.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-zh/strings.xml`
- `app/build.gradle`
- `local.properties`

### 提交建议

1. 在 `local.properties` 填入你的 API Key
2. 运行 `./gradlew assembleDebug` 构建 APK
3. 测试功能：
   - 计算 BMI
   - 获取 AI 建议（中英文）
   - 重置后清除建议
4. 提交源代码（不要提交 `local.properties` 中的真实 Key）

### 注意事项

- API Key 不要提交到 Git
- 确保设备有网络连接
- 首次调用可能需要 2-5 秒
- 如果 API 配额用尽，会返回错误
