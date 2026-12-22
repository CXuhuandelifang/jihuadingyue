# 计划订阅 (JiHuaDingYue)

<p align="left">
  <img src="fastlane/metadata/android/zh-CN/images/icon.png" width="88" alt="计划订阅应用图标" />
</p>

**专注「海外虚拟卡防断供」与「免费试用防反薅」的纯本机离线 Android 订阅管理工具。**  
`0 联网权限` · `0 广告与追踪 SDK` · `Jetpack Compose Material 3` · `MIT 开源协议`

---

## 核心特性

- **首页焦点聚光舞台**：自动将近期即将扣款、免费试用即将转正、绑定储值卡存在余额缺口的订阅置顶，一眼看清还差多少钱，支持一键「记已付」或一键「取消试用订阅」。
- **全量自定义扣款卡包**：
  - **储值预付模式**（适合 WildCard / Dupay 等美元港币虚拟卡、支付宝小荷包）：结合每张卡独立的预警天数窗口（7 / 14 / 30 / 60 天）与跨境货转手续费模拟（0%–2.5%），自动提前算出精确补差金额。
  - **免充值自动代扣模式**（适合信用卡、花呗）：统计未来待代扣总额，绝不误报余额缺口。
  - 支持实时卡面预览、预设深邃专色与任意 `#RRGGBB` 色值、尾号标识与右上角卡组织角标定制。
- **免费试用看护与一键取消订阅**：开启「免费试用转正保底强提醒」后强制提前置顶提醒；在编辑弹窗底栏、订阅目录或首页试用卡上均可一键切换「取消订阅」，立即归零后续花费预测与卡缺口。
- **独立八币种离线汇率换算器**：内置 `CNY / USD / HKD / JPY / EUR / GBP / TWD / SGD` 离线参考基准汇率并支持随时手动校准自定义牌价，支持连续输入即时双向折算、跨境刷卡损耗模拟与日/月/年周期摊销试算，换算金额可一键直建订阅。
- **6 个月现金流波峰预测**：柱状可视化未来半年每月预计支出，提前识别年付会员续费波峰。
- **100% 离线隐私金库**：`AndroidManifest.xml` **未声明 `INTERNET` 权限**；支持无损 `JSON` 备份导入导出（换机秒迁移）与 Excel / WPS 直接可读的 UTF-8 BOM `CSV` 对账单导出；支持白天 / 夜间 / 跟随系统外观与 90%–120% 四档字号缩放。

---

## 界面预览

| 焦点舞台 (夜间模式) | 自定义扣款卡包 | 花费波峰预测 | 八币种汇率换算 | 应用设置中心 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/1.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/2.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/3.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/4.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/5.png" width="160"/> |

---

## 下载安装

前往右侧 **[Releases 页面](../../releases)** 下载最新正式签名版 `.apk`（Android 8.0 / API 26 及以上设备直接安装即可）。  
发布附件附带 `SHA256SUMS.txt` 供校验完整性。

---

## 从源码构建

环境要求：**JDK 17** + **Android SDK 35**

```bash
git clone https://github.com/CXuhuandelifang/jihuadingyue.git
cd jihuadingyue
./gradlew testDebugUnitTest assembleRelease
```

> 注：仓库已配置移除 AGP 专有 `DEPENDENCY_INFO_BLOCK`，当根目录不存在私有 `keystore.properties` 时可直接在干净环境中完成可复现构建（完全兼容 F-Droid / IzzyOnDroid 构建规范）。

---

## 隐私与开源协议

- 隐私政策详见 [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
- 本项目基于 [MIT License](LICENSE) 开源发布。
