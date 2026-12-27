<p align="center">
  <img src="ios/Assets.xcassets/AppIcon.appiconset/Icon-180.png" width="88" alt="EGO">
</p>

<h1 align="center">EGO · 维吾尔语家庭语音助手</h1>
<p align="center">ئۇيغۇرچە ئاۋازلىق ياردەمچى<br>Uyghur voice assistant for Android and iPhone</p>
<p align="center"><a href="#离线体验">离线体验</a> · <a href="docs/BUILD.md">构建说明</a> · <a href="docs/PRIVACY.md">数据与权限</a> · <a href="THIRD_PARTY.md">第三方许可</a></p>

**仅限非商业使用。** 允许免费使用、修改、二次开发和非商业分发。禁止将 EGO 原创内容用于商业目的。详见[非商业使用许可](LICENSE)。

**Noncommercial use only.** Modifications and noncommercial redistribution are welcome. Commercial use is prohibited. See the [license](LICENSE).

一句「ئىككى مىنۇتتىن كېيىن ئەسكەرت」（两分钟后提醒我），就能在本机设置提醒。没听清回答，可以点重听。EGO 会再读一遍原来的内容，不会再设一次提醒，也不会为重听重新请求模型。

EGO 面向习惯说维吾尔语、对手机菜单不熟悉的家人。默认使用标准对话界面，也可以选择只有几个大按钮的简洁首页。系统会记住这个选择。

<p align="center">
  <img src="docs/images/simple.png" alt="维语简洁首页与提醒回复" width="30%">
  <img src="docs/images/choose.png" alt="切换首页模式" width="30%">
  <img src="docs/images/replay.png" alt="深色标准对话与重听操作" width="30%">
</p>

<p align="center"><sub>以上为模拟手机尺寸的界面预览，使用示例数据。另见 <a href="docs/images/android-ug.png">Android 维文界面</a>。</sub></p>

## 离线体验

只需 Node.js，无需手机、模型文件、API 密钥或 npm 依赖。在仓库根目录运行

```sh
node tools/preview.cjs
```

双击生成的 `build/EGO-demo.html`。点顶部的「换首页」，再点中央麦克风，体验一条模拟维语指令。可以切换中维界面、查看设置和重听交互。演示使用 iOS 版的网页界面和预设回答，无声、不录音、不拨号、不发送通知。刷新后演示数据清空。

## 手机端功能

| 使用场景 | EGO 的处理方式 |
| --- | --- |
| 听懂和朗读维语 | 本机识别，两种维语合成声音，支持重新朗读已完成的回复 |
| 连续提问 | 默认在播完后等待约 10 秒。结束任务后重新打开进入新对话 |
| 提醒和联系家人 | 本地解析计时、闹钟和每日提醒。拨号默认练习，先核对联系人再确认 |
| 选择界面 | 中文、维吾尔文和英文，支持从右到左的排版。简洁首页长按齿轮约两秒进入设置 |
| 查询和问答 | 天气查询需要联网。DeepSeek 在线问答使用自己的密钥，可选联网搜索。1M 是请求预算目标，实际受所选模型和服务端限制 |

## 项目状态

| 平台 | 版本 | 当前验证范围 |
| --- | --- | --- |
| [Android](android/) | 2.0.0-rc2 · Android 8+ | Java 客户端、桌面小组件、本地语音和家庭指令。已在 Windows 构建并检查包体。系统助手入口、锁屏唤醒和厂商后台管理需要真机验证 |
| [iPhone](ios/) | 2.0.0 b22 · iOS 16+ | UIKit、WKWebView、C 语音处理和长按应用图标的快捷操作。唤醒仅在前台可用。尚未在 Xcode 编译或 iPhone 真机验证 |

当前发布内容为开发中的源码。完整手机构建依赖独立的离线资源包，**单独克隆代码只能直接运行界面演示和部分测试**。仓库不包含可安装包、模型权重、开发者证书或 API 密钥。开始前请看[构建说明](docs/BUILD.md)。

## 使用与反馈

请先用非关键提醒和练习拨号测试。识别可能听错时间、数字和称呼。重要提醒请保留可靠的备用方式。反馈时可使用 [问题模板](.github/ISSUE_TEMPLATE/bug_report.md)，请勿附上真实录音、联系人、聊天记录或密钥。

## 许可范围

个人自用、学习、非商业研究和为家人定制都可以。销售改版、广告变现、收费托管和集成进商业产品均不在授权范围内，即使面向用户免费也一样。修改者可以自行选择是否公开修改部分的源码。详见 [LICENSE](LICENSE)。

第三方材料保留原许可，两种语音模型也有非商业使用条件。请分别查阅[第三方声明](THIRD_PARTY.md)。
