# 鲸看 WhaleView

Clean Web. Better Experience.

一个极简的安卓视频网页浏览器：视频增强、智能元素隐藏、AI 助手、极简阅读模式。
不收集数据、不插广告、无账号，**完全开源**。

## 功能

### 01 视频播放增强
- 识别网页播放器（`<video>`），0.5x ~ 3x 倍速
- **按站点记住**你的倍速设置
- 网页原生全屏、保持屏幕常亮（后台听）
- 媒体列表：一键列出页面里的视频/图片链接

### 02 智能元素隐藏
- **长按网页 → 点一下元素** → 永久隐藏（广告、登录弹窗、下载横幅都行）
- 规则按站点记忆
- 规则可导出/导入（分享给朋友）
- 内置 B站 / 小红书 / 知乎 / 微博 去广告+去弹窗规则（尽力而为）

### 03 AI 助手
- 兼容 OpenAI 格式接口（DeepSeek / OpenAI / 各类中转均可）
- 「总结当前网页」「翻译当前网页」
- 结果可一键复制
- **只在你点按钮时联网**，Key 只存本机

### 04 极简阅读模式
- 自动提取正文，隐藏其余元素
- 字号可调
- 导出 TXT（到 `/sdcard/Download/鲸看/`）
- 导出 PDF（系统打印）

## 安装
从 Releases 下载 APK，允许未知来源安装即可。

## 构建
需要 JDK 17、Android SDK 的 `android.jar`、R8：
```bash
javac -source 8 -target 8 -bootclasspath android.jar -d classes $(find src -name '*.java')
java -cp r8.jar com.android.tools.r8.D8 --lib android.jar --min-api 26 --output dex $(find classes -name '*.class')
aapt package -f -M AndroidManifest.xml -S res -A assets -I android.jar -F unsigned.apk
(cd dex && aapt add ../unsigned.apk classes.dex)
zipalign -f 4 unsigned.apk aligned.apk
apksigner sign --ks your.jks --out whaleview.apk aligned.apk
```

## 已知限制
- 部分网站播放器在 iframe 内，倍速可能不生效
- 抖音等站点对非浏览器环境有限制（会推落地页），这不是本应用能绕过的
- 去广告/元素隐藏依赖选择器，站点改版会失效（用「点选隐藏」补）

## 隐私
- 无统计、无广告、无账号
- 浏览记录只存本机
- AI 功能仅在你点按钮时把页面文本发给你配置的接口

## 许可
GPL-3.0，见 LICENSE。

## 致谢
- **DeepSeek** —— 模型与运行环境
- **ChatGPT** —— 图标与设计协助
- **血黎** —— 测试与反馈

以及每一个用过它的人。
