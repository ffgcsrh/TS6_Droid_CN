# TS6_Droid_CN 项目开发规则

本文件为 `ffgcsrh/TS6_Droid_CN`（`main` 分支）的常驻开发约束，修改代码或发布更新前必须遵守。

## 1. 必做硬性约束（发版与文档同步）

1. **每次修改或更新后必须及时同步 `README.md` 与版本号**
   - 凡涉及功能新增、优化、Bug 修复或批次收尾，都必须同步完成以下两项：
     - 递增 `app/build.gradle.kts` 中的 `versionCode` 与 `versionName`。
     - 更新 `README.md`：顶部当前版本说明、更新日志（Changelog），以及功能进度清单中的勾选状态（`- [x]`）。
   - `README.md` 必须使用纯标准 Markdown，**禁止**写入 HTML 内联标签（如 `<a href=...>`）。
2. **严禁触碰上游仓库**
   - 所有读取、提交、推送与 CI 操作仅针对 `ffgcsrh/TS6_Droid_CN` 的 `main` 分支，**绝不**向上游 `L0ckS3N/TS6_Droid_CN` 推送或提 PR。
3. **功能边界、版权策略与正式版隔离**
   - 不纳入依赖官方封闭云服务的 myTS / Matrix 账号同步，以及高复杂度 P2P 屏幕共享 / 1v1 音视频直连。
   - 不在公开仓库内置或分发官方受版权保护的 `.wav` 音效文件；提示音保持「内置合成音 + 本地自定义音频导入（`.wav`/`.mp3`/`.ogg`）+ 一键试听（聆听）+ 一键恢复」方案。
   - 专属主题及角色图片仅存放在 `app/src/debug/` 源集中作为测试版独立内容；`release` 正式版通过 `app/src/release/` 空实现完全剔除相关素材与入口；**`README.md` 不得写入专属主题及角色名称/预览图**。
   - 卡片描边高光（`cardBorder`）默认关闭（`false`），仅通过设置开关按需开启。
4. **中文工作留痕规范**
   - 进度提示、工具操作摘要、回复说明及提交说明（或 `feat:/fix:/docs:` 前缀 + 中文描述）统一使用简洁的简体中文。
   - 代码标识符、文件路径、命令参数与原始编译/运行报错日志保留原文，不逐行翻译，避免丢失排查关键字或浪费 token。

## 2. UI、主题与文案规范

- **主题完全解耦**：维护 4 套专属主题与自由定制（`themePreset == 0`）两套并行模式。专属主题相关布局与控件（无遮挡壁纸首页、风格化 `+` 按钮 `ExclusiveStyledFab`）不得破坏自由定制模式。
- **动态取色**：所有新增弹窗、设置项、状态条、芯片与图标必须同时适配 4 套专属主题与自由定制，使用 `MaterialTheme.colorScheme` 动态取色，避免硬编码黑/白。
- **面向大众用户的文案**：
  - 设置项主标题统一采用官方 TeamSpeak 6 简体中文标准命名，保持单行简洁。
  - **禁止**在主标题中使用括号开发备注（如 `(AEC)`、`(AGC)`）或个人应用名（如 `PiliPlus`）。
  - 补充说明统一通过副标题（`SettingsSwitchRow(..., subtitle = "...")` 或 `MaterialTheme.typography.bodySmall` + `MaterialTheme.colorScheme.onSurfaceVariant`）放在主标题下方。

## 3. 构建、签名与 CI

- **CI 工作流**：使用 GitHub Actions `Android CI (Precompiled SO Build)`（`android-build.yml`）验证编译并产出 Debug APK（依赖预编译 `libtslib_jni.so`）。
- **原生库约定**：纯 Kotlin/Java 改动无需重编 Rust；若修改 `tslib` 原生接口（如挪人/踢人 `nativeMoveClient` / `nativeKickClient`），必须同步更新 `arm64-v8a/libtslib_jni.so`（或调整 CI 编译链）。
- **固定签名与覆盖升级**：保留仓库内 `app/debug-test.keystore`，确保测试版可持续覆盖安装。
- **录音导出权限**：`CallRecorder.kt` 在 Android 10+（API 29+）经 `MediaStore.Downloads` 写入 `Download/TS6_Droid_Recordings/`，无需额外申请 `WRITE_EXTERNAL_STORAGE` 运行时权限；低版本回退至 `context.getExternalFilesDir(Environment.DIRECTORY_MUSIC)`。

## 4. 代码细节与踩坑备忘

- **Compose `Canvas` 参数名遮蔽**：包含 `Canvas { ... }` 的 Composable 不要将参数命名为 `size`（会遮蔽 `DrawScope.size`），应使用 `buttonSize` 等显式命名。
- **`Appearance` 层级与 setter**：`Appearance` 是 `dev.tsdroid.data` 包下的顶层数据类（不是 `SettingsStore.Appearance`）；`SettingsPage.kt` 中 `LocalAppearance.current` 的局部变量名为 `prefs`；`SettingsStore` 的 setter 均为 `suspend fun`，需在 `scope.launch { ... }` 中调用。
- **服务单例访问**：`TsConnectionService` 不使用 `onBind`（返回 `null`），UI / ViewModel 通过 `TsConnectionService.instance` 访问 `audioBridge` 与 `tsClient`。
- **底层事件名**：收到聊天消息的事件类型为 `"text_message"`（字段 `sender_id`、`sender_name`、`message`、`target`），收到戳人的事件类型为 `"poked"`。
- **音频参数基准**：`AudioBridge` 采集与播放均为 `48000 Hz`、单声道（Mono）、`16-bit PCM`、每帧 `20ms`（`960` samples / `1920` bytes）。
