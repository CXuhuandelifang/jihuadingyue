# 「计划订阅」路线 A 零成本上架与公开发布实操指南

所有工程改造、正式签名证书、Fastlane 商店图文元数据与纯净 APK 均已准备完毕！你只需按下面 **3 步（全程免费、约 10 分钟）** 操作，即可让全球和国内用户安全下载安装：

---

## 第一步：发布到 GitHub Releases（获得永久官方下载页 · 5 分钟）

1. 登录 GitHub，点击右上角 **`+` → `New repository`**：
   - **Repository name**：填 `jihuadingyue`
   - **Public / Private**：选 **`Public`**（公开仓库才能免费上 F-Droid / IzzyOnDroid，且 `.gitignore` 已自动保护你的私钥绝不上传！）
   - 不要勾选 `Add a README file`（本地已经为你写好了带五张截图的精美 `README.md`），直接点 **`Create repository`**。

2. 在项目根目录 `d:\antigravityprogect\app\jihuadingyue` 打开终端，依次执行以下命令推送源码：
   ```powershell
   git init
   git add .
   git commit -m "feat: initial public release v1.3.0"
   git branch -M main
   git remote add origin https://github.com/CXuhuandelifang/jihuadingyue.git
   git push -u origin main
   ```

3. 在 GitHub 仓库右侧点击 **`Releases` → `Create a new release`**：
   - **Choose a tag**：输入 `v1.3.0` 并点 `Create new tag: v1.3.0 on publish`
   - **Release title**：`计划订阅 v1.3.0 · 零联网权限离线订阅与扣款卡管家`
   - **Attach binaries（上传附件）**：把根目录下的 **`计划订阅-v1.3.0-release.apk`**（建议同时传一份英文文件名副本 **`JiHuaDingYue-v1.3.0-release.apk`**，方便 IzzyOnDroid 自动抓取）和 **`SHA256SUMS.txt`** 拖进去！
   - 点击绿色按钮 **`Publish release`** —— 你的官方下载页立刻上线！

---

## 第二步：上架全球开源纯净商店 IzzyOnDroid / F-Droid（获得商店背书与自动更新 · 3 分钟）

**IzzyOnDroid** 是 F-Droid 生态最大的官方合作软件源（所有装了 `F-Droid`、`Droid-ify`、`Neo Store`、`Obtainium` 的安卓用户都能直接在商店里搜到并一键更新你的 App！），且我们已经为你配好了 `dependenciesInfo { includeInApk = false }` 与全套 `fastlane/` 元数据，**100% 符合其严苛的无追踪绿色认证**！

1. 完成第一步（GitHub Release 已发布且带 `.apk` 附件）后，打开 IzzyOnDroid 收录申请页：  
   `https://gitlab.com/IzzyOnDroid/repo/-/issues/new`（注册登录 GitLab 即可）
2. **Title（标题）** 填：
   ```text
   Inclusion request: com.jihuadingyue.app (JiHuaDingYue / 计划订阅)
   ```
3. **Description（内容）** 直接复制粘贴下面这段现成英文模板（把 `<你的GitHub用户名>` 换掉即可）：
   ```markdown
   * **App Name:** JiHuaDingYue (计划订阅)
   * **Package Name:** `com.jihuadingyue.app`
   * **Source Code URL:** https://github.com/CXuhuandelifang/jihuadingyue
   * **Releases URL:** https://github.com/CXuhuandelifang/jihuadingyue/releases
   * **License:** MIT
   * **Short Summary:** 100% offline subscription & prepaid card shortfall tracker with 8-currency FX converter (zero INTERNET permission, zero trackers, AGP DependencyInfo block disabled, Fastlane metadata included).
   ```
4. 提交后，通常 **1–3 天内** 维护者就会审核通过并自动抓取你的图标、五张截图和更新日志上架！以后你只要在 GitHub 发新 Release，商店每天自动同步更新！

---

## 第三步：国内社区破圈引流（酷安动态 / 小红书 / V2EX / 少数派 · 直接抄作业）

国内很多用户访问 GitHub 较慢，你可以把 **`计划订阅-v1.3.0-release.apk`** 顺手传一份到 **123云盘 / 蓝奏云 / 夸克网盘**（免登录不限速下载），然后用下面这段文案发到 **酷安（发动态话题 `#独立开发` `#安卓应用推荐`）**、**小红书** 或 **V2EX（分享创造节点）**：

> **【自研免费开源】做了一个 0 联网权限的安卓订阅与虚拟卡防拒付管家：计划订阅 v1.3.0**
>
> 平时订 ChatGPT、Apple Music、iCloud 还有各种年付会员，经常遇到两个痛点：
> 1. 绑海外虚拟卡或小荷包时，卡里差一两刀没注意，半夜扣款失败直接拒付甚至伤卡；
> 2. 薅免费试用忘记提前退订，到期直接被反薅一整月/一整年。
>
> 市面上的订阅工具大多要联网登录或收费订阅，干脆自己用 Jetpack Compose 搓了一个**纯本机离线版「计划订阅」**：
> - **真·零联网权限**：系统权限页直接可查，连 `INTERNET` 权限都没申请，卡号尾号和账单 100% 只存自己手机本地；
> - **扣款卡差额预警 + 信用卡代扣双模式**：虚拟卡支持叠加 +1.5% 跨境货转损耗算出精确缺口，信用卡免充值代扣不误报缺口，卡面颜色和角标都能自定义；
> - **免费试用强提醒 + 一键退订**：试用转正前自动置顶首页聚光舞台；
> - **内置八币种离线汇率换算器（支持自定义牌价与输入即时折算）** + **6 个月支出波峰预测** + **白天/夜间模式与字号调节** + **JSON/CSV 离线备份导出**。
>
> 完全免费无广告、MIT 开源：
> - GitHub 下载与源码：`https://github.com/CXuhuandelifang/jihuadingyue/releases`
> - 国内网盘直装包：`<粘贴你的蓝奏云/123云盘链接>`

---

## 附：一定要记牢的 2 个重要提醒

1. **备份好你的正式签名私钥！**  
   请把项目目录下的 `keystore/jihuadingyue-release.jks` 和 `keystore.properties` 复制一份存到你的私人网盘或 U 盘。以后无论是发 `v1.4.0` 还是将来上 Google Play，都用这一把钥匙签名，所有老用户都能直接无损覆盖升级。
2. **你自己手机首次从旧测试版切到 `v1.3.0` 正式签名版时**：  
   因为之前的 `v1.2.2` 用的是临时测试签名，而 `v1.3.0` 换成了你专属的永久正式签名，你自己的手机如果装过旧版，请先在旧版「设置 → 导出 JSON 备份」→ 卸载旧版一次 → 安装 `v1.3.0` 正式版 → 「设置 → 覆盖恢复 JSON」。**从 `v1.3.0` 开始往后所有新版本，就再也不需要卸载了！**
