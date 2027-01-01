# 计划订阅 (JiHuaDingYue)

<p align="left">
  <img src="fastlane/metadata/android/zh-CN/images/icon.png" width="88" alt="计划订阅应用图标" />
</p>

**给你的自动扣费装个「贴心守门员」——不联网、不打扰的纯本机 Android 订阅与扣款卡小管家。**  
`0 联网权限` · `0 广告与统计 SDK` · `Jetpack Compose Material 3` · `MIT 开源协议`

---

## 为什么要做它？

每次绑海外虚拟卡订 ChatGPT、iCloud，或者顺手点开某个 App 的「免费试用 7 天」，总有两件让人提心吊胆的小事：
- **怕卡里差几毛钱被拒付**：半夜自动扣费失败，轻则服务断供，重则虚拟卡被风控扣罚金；
- **怕免费试用忘了退订**：本来只想体验几天，一忙起来直接被悄悄扣走一整月甚至一整年的会员费。

**「计划订阅」** 就是专门帮你盯住这两件事的随身小账本：

- **一眼看清「最近谁要扣钱」**：打开首页不给你塞满屏复杂报表，只把最近快到期的会员、快转正的免费试用、以及卡里余额不够的账单轻轻推到你眼前。付过了点一下顺延，不想续了点一下直接取消。
- **替你的虚拟卡和小荷包「提前算好账」**：
  - **储值卡 / 小荷包**：提前帮你算好接下来几天够不够扣，连海外刷卡那 1%～2% 的隐形货转手续费都能一起算进去，差多少补多少，支持自己挑顺眼的卡面颜色和角标。
  - **信用卡 / 花呗**：切到「免充值代扣」就只帮你安静统计待扣总额，绝不会瞎报余额不足。
- **专治「免费试用忘退订」**：只要标成免费试用，就算忘了设提醒，在真正扣钱转正前它也会提前跳出来拦住你；不想留了随时一键取消试用，一分冤枉钱都不花。
- **随手算清外币会员到底贵不贵**：看见 `$20/月`、`HK$78/月` 或 `JP¥1280/月` 心里没概念？内置离线换算器敲几个数字马上折成人民币，摊到每天、每月多少钱清清楚楚，参考汇率还能按你自己的刷卡价随时微调。
- **预知哪个月「年付扎堆」**：一眼看出未来半年哪个月有京东 PLUS、云盘年卡集中扣费，不再月底吃土。
- **安安静静待在你的手机里（0 联网权限）**：连系统的 `INTERNET` 联网权限都没申请，不用注册登录，没有广告和后台统计。你的每一张卡尾号、每一笔账单都只留在你自己手机里；支持白天/夜间模式与字号调节，换手机时导出一份 `JSON` 备份或 `CSV` 表格就能完整带走。

---

## 界面预览

| 焦点舞台 (夜间模式) | 自定义扣款卡包 | 花费波峰预测 | 八币种汇率换算 | 应用设置中心 |
| :---: | :---: | :---: | :---: | :---: |
| <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/1.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/2.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/3.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/4.png" width="160"/> | <img src="fastlane/metadata/android/zh-CN/images/phoneScreenshots/5.png" width="160"/> |

---

## 下载安装

前往 **[最新版本](https://github.com/CXuhuandelifang/jihuadingyue/releases/latest)** 下载文件名以 `-release.apk` 结尾的安装包，支持 Android 8.0 及以上。已安装本仓库正式版的用户可以直接覆盖升级，无需卸载。

### 怎么确认后台提醒能收到？

打开「设置 → 通知与到期提醒」，允许系统通知，点击「1 分钟后测试后台通知」。看到「已排队」后返回桌面，稍后下拉通知栏查看。系统省电策略可能延迟任务执行。

- 通知栏有消息但没弹窗时，点「通知渠道」，检查对应类别的悬浮通知设置。
- 清理后台后收不到时，回到设置页对照预计时间和实际执行时间。若只在重新打开应用后才执行，请检查自启动和后台省电限制。小米或红米用户也可以在手机管家的加速设置中锁定后台应用。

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
