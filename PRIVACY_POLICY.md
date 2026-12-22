# 隐私政策与离线安全声明（Privacy Policy）

**生效日期：2026 年 12 月 22 日**  
**适用应用：计划订阅（包名：`com.jihuadingyue.app`）**

## 1. 核心承诺：100% 纯本机离线运行

「计划订阅」在架构层面彻底杜绝任何数据上传行为：
- **零联网权限**：应用在 `AndroidManifest.xml` 中**未申请 `android.permission.INTERNET` 权限**，操作系统从底层阻断任何联网通信可能。
- **零第三方追踪与广告 SDK**：不包含任何统计分析 SDK、崩溃上报 SDK 或广告组件。
- **零账号体系**：无需手机号、邮箱注册或登录即可完整使用全部功能。

## 2. 数据存储与流向

您在应用中录入的所有信息——包括订阅名称、周期金额、自定义汇率、扣款账户名称/尾号标识、卡内余额与历史账单流水——**100% 仅保存在您手机本地的私有沙盒数据库（Room SQLite）与偏好设置（DataStore）中**。

除您本人主动在「设置 → 本地数据金库」点击「导出 JSON 备份」或「导出 CSV 对账单」并手动选择保存位置外，没有任何数据会离开您的设备。

## 3. 系统权限用途说明

本应用仅在必要场景下使用以下两项系统基础能力：
1. **`POST_NOTIFICATIONS`（发送通知权限，可选）**：仅用于在本机后台定时核算出订阅即将到期、免费试用即将转正或绑定储值卡存在余额缺口时，向您的手机系统通知栏发送本地提醒。即使拒绝该权限，应用内所有功能仍可正常使用。
2. **`RECEIVE_BOOT_COMPLETED`（开机广播恢复）**：仅用于在手机重启后恢复 Jetpack WorkManager 本地定时巡检计划，不读取任何设备识别码或个人隐私信息。

## 4. 数据删除与迁移

- 您可随时在应用内「设置 → 本地数据金库 → 清空全部本地数据」一键彻底擦除所有本机记录，或直接卸载本应用以由 Android 系统自动销毁应用沙盒。
- 更换设备时，可通过导出/导入 UTF-8 JSON 备份文件完成点对点离线迁移。

---

## English Summary

**JiHuaDingYue (`com.jihuadingyue.app`)** is a 100% offline Android application:
- **Zero Network Access**: The app does **not** request `android.permission.INTERNET`. No user data can ever leave your device automatically.
- **Zero Trackers / Zero Ads**: No analytics, telemetry, crash-reporting, or advertising SDKs are included.
- **Local-Only Storage**: All subscriptions, payment card balances, custom exchange rates, and billing history are stored exclusively on your device in Android's private app storage, with optional user-initiated JSON/CSV file export.
