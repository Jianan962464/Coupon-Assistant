# 卡券管家 · Coupon Assistant

免登录、本地离线管理优惠券、礼品卡与会员卡的 Android App，到期前提醒，避免卡券过期浪费。

## 项目定位

- 个人卡券钱包：所有数据只存手机本地，不注册账号、不联网同步
- 解决「券太多记不住、过期才想起来」的问题

## 功能清单

- **卡券钱包**：列表管理全部卡券，按类型/分类筛选
- **新增/编辑/详情**：录入满减券、折扣券、现金券、礼品卡、兑换券、会员权益等
- **标记已用**：用掉的券归档，不再提醒
- **到期提醒**：可设置提前提醒天数，到期前及时通知
- **统计页**：节省金额等使用统计

## 技术栈

- Kotlin + Jetpack Compose（Material 3）
- Room 本地数据库，ViewModel 状态管理，Coil 图片加载
- Firebase/Firestore 云同步仅留蓝图（规则文件在仓），当前未启用，纯本地运行

## 构建方式

### GitHub Actions（推荐）

推送到 `main` 分支自动触发 **Build Android APK**（JDK 21 + Android SDK + Gradle），在 Actions 运行记录底部 Artifacts 下载 `app-debug-apk` 安装。

### 本地构建

用 Android Studio 打开工程直接运行，或命令行：

```bash
gradle :app:assembleDebug
```

产物位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 现状与待办

- 现状：完整初版，钱包/编辑/详情/提醒/统计五屏齐全，云端构建已跑通出包，待真机安装验收
- 待办：补 `gradlew` wrapper 与正式签名；真机验证提醒通知；视需要决定是否接入云同步；补单元测试（当前只有示例测试）
- 说明：`google-services.json` 缺失不阻塞本地功能构建

## v2.0 UI 收口与固定签名（2026-12-27）
- 圆角统一四档令牌（10/16/22/28dp），Chip 统一胶囊形；分类色与临期状态色补深色提亮版；清理模板紫/青残留色；中文排版行高与字距收紧。
- 签名统一固定 keystore（`debug.keystore.base64` 入仓，CI 解码；debug 与 release 共用同一签名），后续版本可直接覆盖安装。注意：与旧 debug 版（每构建随机生成）签名不同，装 v2.0 前需先卸载旧版一次，之后同签名覆盖。
