# What2Eat

<img width="400" height="800" alt="image" src="https://github.com/user-attachments/assets/b9645183-2109-4811-92d5-4863951ab6e8" />
<img width="400" height="800" alt="image" src="https://github.com/user-attachments/assets/97a10d33-ab5d-4b2e-aa4f-5f6d7eb527a3" />

> 一款帮助情侣共同决定「今晚吃什么」的 Android 应用。本地优先、开源、无账号。
> An Android app that helps couples decide what to eat together. Local-first, open source, no accounts.

[![Release](https://img.shields.io/github/v/release/ChingDunkYuk/What2Eat)](https://github.com/ChingDunkYuk/What2Eat/releases)
[![Tests](https://img.shields.io/badge/JVM%20tests-298%20green)](CHANGELOG.md)
[![minSdk](https://img.shields.io/badge/minSdk-26-blue)](app/build.gradle.kts)

---

## 简介 / Overview

**What2Eat** 是一款面向情侣、伴侣以及有选择困难用户的本地优先型吃饭决策应用。

它不是另一个餐厅点评平台，也不维护庞大的商户数据库。它只关注一个更简单、但每天都很真实的问题：

> 今晚到底吃什么？

应用通过双方偏好、当前状态、预算、用餐方式、历史记录和自建吃饭池，快速形成一个可执行的共同决定；决定之后再把结果交给大众点评 / 美团 / 地图 / 浏览器去执行。

Instead of becoming another restaurant review platform, What2Eat helps you **decide first**, then hands off to maps, browsers, or food platforms for execution.

---

## 为什么做这个项目 / Why

> 「今晚吃什么？」
> 「都可以。」
> 「那吃火锅？」
> 「今天不太想。」
> 「那你想吃什么？」
> 「不知道。」

**这段对话不是编的——它真实发生在作者和女朋友之间，What2Eat 就是她给的灵感。**

问题通常不是「附近没有餐厅」，而是：双方没有明确目标、一直互相否定选项、收藏了很多店但真正决定时找不到、总在同几家店之间循环。

What2Eat 把这个过程从 `反复讨论` 变成：

`表达偏好 → 找共同候选 → 给出推荐 → 去找餐厅`

---

## 功能一览 / Features

### 三重决策玩法
- **先决定吃什么**：本次条件（人物/用餐方式/状态/预算/距离）→ 双方独立隐私选择（想吃/可以/不吃/都可以）→ 共同候选 → 最终推荐 → 外部平台搜店
- **扇形灵签抽卡（140 款全菜系 / 我的吃饭池）**：内置 8 大菜系 **140 款菜色**（粤港茶记/川湘地方菜/火锅鸡煲/粉面快餐/饺子小吃/日韩东南亚/西式轻食/烧烤糖水）与自建吃饭池自由切换，支持应用内「**+ 加菜**」随时新增/移除自定义私房菜；支持 7 支扇形烫金灵签逐张发牌、3D 翻牌揭晓、四角星芒粒子绽放、朱砂「上上食签」盖印、粤语食签「宜/忌/签解」及偷睇余牌彩蛋
- **从吃饭池决定**：支持标签偏好、`30 分钟内快吃` 约束与双人公平权重（`min * 0.7 + avg * 0.3`），基于长期积累的个人数据决策，越用越懂你

### 吃饭池（你的长期数据资产）
- 六大列表：常吃 / 吃过 / 待尝试 / 外卖 / 在家做 / 踩雷
- 标签（含颜色、顶部彩色 `TagChip` 快捷筛选、联想 chips 与管理面板：选色/重命名/合并/删除）、区域、预计用时、备注、原始链接
- **待整理收件箱**：分享进来的草稿与正式池严格隔离（不混入「全部」与抽签），轻触卡片弹出**单步整理抽屉**（改店名 + 商圈 + 选列表一步入库），并支持显性「批量」多选归类/删除
- **吃后打卡与列表流转闭环**：首页「最近帮衬」（48h 轻提醒）、历史页与铺头详情页均支持一键拉起「吃后打卡」抽屉——流转至「常吃 / 吃过 / 踩雷」、双人心情脸打分与吃后感无损追加，零数据库迁移
- 具体人物独立偏好、长期不吃（硬排除）、停用/删除（历史引用保护）、详情页一键搜店与打卡

### 分享导入与店名识别（本项目最硬核的部分）
从美团 / 大众点评 App 直接分享到 What2Eat，自动解析店铺链接并**抓取真实店名**：

- dpurl.cn 短链解析 → HTTP 重定向链探测 → 唤起页 poiId 提取 → 多候选 URL 派生
- **主文档代理**：WebView 永不自己请求主文档，302→`imeituan://` 唤起链在 Java 侧掐断（**绝不会把你拽回美团 App**）
- JS 数据劫持：拦截美团数据接口 JSON 提取店名；多重护栏防止营销页/登录页/验证码标题被当店名
- **验证墙人工通过**：撞风控墙时弹出全屏验证页，滑一次块 → 设备进入信任期 → 之后分享直接出店名
- 一切失败安全兜底：拿不到店名就落「待整理」手动填，不阻塞收纳

### 历史与统计
- 统计卡（总决定/本月/平均换一个/最常吃 Top5）+ 按日分组时间线
- **五维筛选**：时间（近 7 天/本月）/ 人物 / 模式 / 所属列表 / 标签
- **月度吃饭报告**：本月次数、最常吃、换一率、上月环比
- 再次搜索：任意历史记录一键回平台找店

### 工程基建与视觉体验
- **V5 暖奶油极简风**：暖奶油米杏画布 `#FEF5EA` + 纯白微边线悬浮卡 + 统一暖柿橘 `#E8632B` + 悬浮胶囊底栏 + 深浅色模式自适应
- **情侣模式与粤语旁白**：支持单人 / 情侣模式一键切换，原版透明底吉祥物「饭团仔」与桌面情侣筷子爱心图标，首页粤语旁白随切页自动轮换
- 数据备份/恢复（SAF 导出导入，全 12 表 JSON，事务原子替换）
- 弹跳微交互体系（按压回弹/交错入场/3D 翻牌与 Canvas 星芒粒子）
- **崩溃捕获**：闪退后重开自动弹堆栈一键复制（无 adb 排障）
- 抓取诊断面板：分享确认页内实时日志一键复制

---

## 下载 / Download

[**Releases 页面**](https://github.com/ChingDunkYuk/What2Eat/releases) 下载最新 APK，覆盖安装即可（签名一致，数据保留）。要求 Android 8.0（API 26）及以上。

完整版本历史见 [CHANGELOG.md](CHANGELOG.md)。

---

## 构建 / Build

```bash
# Debug（无需任何配置）
./gradlew assembleDebug

# 单元测试（298 项 JVM 测试）
./gradlew testDebugUnitTest

# Release（需要自备签名密钥）
./gradlew assembleRelease
```

Release 构建需自行准备签名：在 `app/keystore.properties` 填入你自己的 `storeFile/storePassword/keyAlias/keyPassword`
（该文件与 `app/keystore/` 均被 .gitignore 排除，不会入库；仓库内不含任何真实密钥）。

## 技术栈 / Tech Stack

- **Kotlin** + **Jetpack Compose**（Material 3）+ **Navigation Compose**
- **Room**（12 表，DB v8）+ **DataStore** + **Hilt**（DI）
- **StateFlow / Coroutines**（viewModelScope 驱动）
- **org.json**（备份序列化；刻意避开反射型序列化库以保 R8 兼容）
- **WebView + HttpURLConnection**（分享店名抓取链：主文档代理/双层拦截/JS 数据劫持）
- 纯 Kotlin 领域层（决策引擎 / 分享解析 / 历史统计 / 筛选判定均可 JVM 单测）

架构：`feature（UI）→ domain（纯 Kotlin 逻辑）→ data（Room/系统服务）`，领域逻辑不依赖 Compose 与 Room。

---

## 开发进度 / Status

| 版本 | 内容 | 状态 |
|---|---|---|
| Stage 0 ~ 5 | 项目骨架 / 人物偏好 / 决策流 / 推荐引擎 / 吃饭池 | ✅ |
| v0.7.x ~ 0.8.x | 分享导入 / 吃饭池决策 / 历史页升级 / 抓取防唤起 | ✅ |
| v0.9.x | 体验补强 / 性能 / 标签管理 / 备份恢复 / UI 动效 | ✅ |
| v1.0.0 | 首个签名 Release（R8，12.2MB→1.86MB） | ✅ |
| v1.1.x | 美团店名抓取强化（JS 数据劫持 / 代理修复 / 护栏） | ✅ |
| v1.2.x | **验证墙人工通过**（滑块信任期）+ 登录态修正 + GitHub 上线 | ✅ |
| v1.3.x | 批量整理 / 标签联想 / 历史三维筛选 / 月报 / 崩溃捕获 / 闪退修复 | ✅ |
| v1.4.0 | 历史筛选 +列表/标签维度 | ✅ |
| v1.5.0 | 历史页取数分层（筛选切换零查询）+ 告警清零 | ✅ |
| v1.6.0 | **标签颜色**（DB v8，预设色板 + 四处着色 + 备份 12 表） | ✅ |
| v1.6.1 ~ 1.6.3 | 吉祥物「饭团仔」手绘迭代 + 启动器图标矢量化 | ✅ |
| v1.6.4 | **吉祥物定稿**（用户选定参考图位图化 + 启动器前景合成） | ✅ |
| v1.6.5 | **桌面图标优化**（情侣筷子爱心版「饭团仔」+ 暖杏渐变底） | ✅ |
| v1.7.0 | **吃饭池决策引擎增强**（标签/30分钟快吃/预算约束 + 双人公平权重 + 彩色标签筛选） | ✅ |
| v1.7.1 | **V5 视觉升级**（暖奶油极简风 + 悬浮胶囊底栏 + 情侣模式 + 粤语旁白） | ✅ |
| v1.8.1 | **扇形灵签抽卡 & 72 款菜色扩充**（3D 翻牌/星芒粒子/朱砂盖印/偷睇彩蛋 + 无损升级同步） | ✅ |
| v1.9.0 | **140 款菜色扩充（8 大分组）& 应用内「+ 加菜」**（新增川湘地方菜/饺子小吃 + 自定义私房菜管理） | ✅ |
| v1.11.1 | **吃后打卡闭环 & 全站 V5 视觉统一 & 待整理抽屉**（首页/历史/详情打卡流转 + 140+ 菜色折叠分组 + 边界/性能全面收口）（当前最新） | ✅ |

---

## 项目原则 / Principles

- **Local First**：核心数据只存本地，无账号无云同步，备份靠手动导出
- **Decision First**：优先解决「做决定」，而不是展示海量餐厅
- **User Data First**：自己存的店和历史，比任何平台数据都重要
- **No Hard Dependency**：点评/美团/地图只用于结果承接，任何一家不可用 App 都照常工作
- **唤起防护优先于功能**：宁可店名抓不到（手动填），绝不允许把用户拽去第三方 App

---

## 项目结构 / Project Structure

```text
com.what2eat
├── core
│   ├── database          # Room 12 表 / DAO / 迁移
│   ├── datastore         # 使用模式等偏好
│   ├── designsystem      # 主题 / 图标 / 动效体系
│   └── navigation        # NavHost
├── data
│   ├── repository        # Repository 实现（Room 事务）
│   ├── search            # 平台搜索承接
│   └── share             # HTTP/WebView 店名抓取链（主文档代理/JS 劫持/诊断日志）
├── domain                # 纯 Kotlin：决策引擎 / 灵签目录 / 吃后反馈 / 分享解析 / 历史统计 / 筛选判定
│   ├── engine
│   ├── fandraw
│   ├── feedback
│   ├── foodpool
│   ├── history
│   ├── share
│   └── repository        # 接口
└── feature               # Compose UI：home / decision / fandraw / foodpool / history /
                          #   pooldecision / shareimport / settings / onboarding
```

---

## 隐私 / Privacy

所有数据保存在设备本地（Room + DataStore），应用无后端、无账号、无埋点。
分享导入功能仅抓取美团/点评的**公开网页**获取店名，不触碰任何账号数据；
美团登录为可选实验功能，仅将 Cookie 存于本机 WebView。

---

如果它解决了你的「今晚吃什么」，欢迎 Star；问题与建议请提 [Issues](https://github.com/ChingDunkYuk/What2Eat/issues)。
