# 🚀 快速开始指南

## 第一步：配置 API Key（必需）

打开 `local.properties` 文件，填入你的阿里云 API Key：

```properties
llm.api.key=sk-你的真实API密钥
```

**如何获取 API Key：**
1. 访问 https://help.aliyun.com/zh/model-studio/use-qwen-by-calling-api
2. 注册/登录阿里云账号
3. 开通"百炼大模型服务"
4. 在控制台创建 API Key
5. 复制 Key 到 `local.properties`

## 第二步：构建项目

在 Android Studio 中打开项目，或命令行构建：

```bash
cd /mnt/d/ProjectStore/Android-Work/60209978_ZhanQuanZhuang_Assignment04/BMI-MVI
./gradlew clean assembleDebug
```

APK 位置：`app/build/outputs/apk/debug/app-debug.apk`

## 第三步：测试功能

### 基本流程
1. 安装 APK 到设备/模拟器
2. 输入信息：
   - 身高：175 cm
   - 体重：70 kg
   - 年龄：25
   - 性别：男
3. 点击"计算 BMI"
4. 查看 BMI 结果（应该在 22.9 左右，正常范围）
5. 点击"获取 AI 健康建议"
6. 等待 2-5 秒，查看 AI 建议

### 测试语言切换
1. 系统语言设为中文 → AI 返回中文建议
2. 系统语言设为英文 → AI 返回英文建议

### 测试错误处理
1. 清空 `local.properties` 的 API Key → 应显示"未配置 API Key"
2. 关闭网络 → 应显示"获取失败，请检查网络"
3. 不计算 BMI 直接点 AI 按钮 → 应显示"请先计算 BMI"

## 第四步：运行单元测试

```bash
./gradlew test
```

测试报告：`app/build/reports/tests/testDebugUnitTest/index.html`

## 第五步：提交作业

### 提交前检查清单
- [ ] API Key 已配置并测试通过
- [ ] 中英文模式都正常工作
- [ ] 错误处理正常
- [ ] 单元测试全部通过
- [ ] `local.properties` 不提交真实 Key（加入 .gitignore）

### 提交内容
```bash
git add .
git commit -m "Assignment 04: BMI Calculator with LLM health suggestions

- Added LLM integration (Alibaba Qwen API)
- MVI architecture with async LLM calls
- Multi-language support (EN/ZH)
- Complete error handling
- Unit tests for LlmService"
```

## 📋 作业要求对照表

| 要求 | 实现 | 验证方法 |
|------|------|----------|
| Send BMI scores to LLM | ✅ 发送 BMI、年龄、性别、分类 | 查看 LlmService.buildPrompt() |
| Show in Report UI | ✅ AI 建议卡片显示在结果下方 | 运行 App 查看 UI |
| Mind the language | ✅ 自动检测语言，LLM 返回对应语言 | 切换系统语言测试 |
| Choose one arch | ✅ MVI（单向数据流） | 查看代码结构 |

## 🎓 架构说明（答辩用）

**为什么选择 MVI？**
- 单向数据流，易于理解和调试
- 状态不可变，易于测试
- 所有 UI 更新通过 State 驱动
- LLM 异步调用不破坏架构一致性

**数据流：**
```
用户点击按钮
  → Intent.FetchHealthSuggestion
  → Reducer 设置 isLoading=true
  → View 显示加载动画
  → ExecutorService 调用 LLM API
  → Intent.SetLlmSuggestion(result)
  → Reducer 更新 State
  → View 渲染建议文本
```

## 🔍 关键代码位置

| 功能 | 文件 | 方法/位置 |
|------|------|-----------|
| LLM API 调用 | LlmService.java | fetchSuggestion() |
| Prompt 构建 | LlmService.java | buildPrompt() |
| 语言检测 | MainActivity.java | fetchAiSuggestion() |
| 状态管理 | MainState.java | llmSuggestion 字段 |
| Intent 定义 | Intent.java | FetchHealthSuggestion 等 |
| Reducer 处理 | MainReducer.java | SetLlmSuggestion 等 |
| UI 渲染 | MainActivity.java | renderLlmState() |
| API Key 配置 | build.gradle | buildConfigField |

## 💡 常见问题

**Q: API 调用失败怎么办？**
A: 检查：1) API Key 是否正确 2) 网络连接 3) 阿里云账户余额

**Q: 响应很慢？**
A: 正常，首次调用 2-5 秒。可以添加加载动画提升用户体验。

**Q: 如何切换模型？**
A: 在 `local.properties` 添加：`llm.model=qwen-turbo`（更快）或 `qwen-max`（更强）

**Q: 可以离线使用吗？**
A: 不可以，LLM 需要网络。可以添加离线缓存作为增强功能。

**Q: API 费用？**
A: 阿里云百炼有免费额度，详见官网。qwen-plus 模型约 0.008元/千 tokens。

## 📚 参考文档

- 完整说明：README_ASSIGNMENT04.md
- 实施总结：IMPLEMENTATION_SUMMARY.md
- API 文档：https://help.aliyun.com/zh/model-studio/use-qwen-by-calling-api

---

**祝你作业顺利！🎉**
