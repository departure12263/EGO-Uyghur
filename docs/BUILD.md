# 从源码体验和构建

所有命令均从仓库根目录运行。仓库使用两个独立客户端。为使单个平台的工程可单独打开，两端各保留一份网页资源，修改公共样式或文案时请分别检查两端。

## 只体验界面

用 Node.js 运行 `node tools/preview.cjs`，打开 `build/EGO-demo.html`。脚本将 iOS 的网页资源、字体和模拟的设备接口合并在本地文件内。不会启动服务器。用 Node.js 24 测试过。

无需资源包即可运行 `node ios/tests/engine.cjs`。若环境中已有可通过 require 加载的 Playwright 和本机 Chrome，还能运行以下模拟测试。测试不使用真实账号或麦克风。

```sh
node android/tests/WebChecks.cjs
node ios/tests/FamilyChecks.cjs
node ios/tests/Integrated.cjs
```

## 还原手机端依赖

需要 Python 3.11 或更高版本。以下命令用 python 表示解释器，Windows 可改为 py -3，macOS 可用 python3。

离线资源包 `EGO-2.0-offline-assets.zip` 由维护者单独保管。它包含两种合成模型、识别模型、词典、合成提示音、唤醒模板和平台运行库。若没有从维护者获得匹配的资源包，请先使用上面的演示和测试。上游原始模型需要经过转换，无法直接替换这些文件。

将资源包放在仓库的上一级目录。保持原始 ZIP，无需手工解压。仅还原一个平台时在两个命令末尾都加 `--platform android` 或 `--platform ios`。

```sh
python tools/assets.py ../EGO-2.0-offline-assets.zip
python tools/assets.py
```

工具校验 [清单](../tools/assets.json) 中的压缩包 SHA-256 和单个文件哈希，按清单还原文件。仅执行第二条命令可以再次校验。已有文件内容不一致时会停止，请先备份本地改动。两端合计 48 个目标文件。请保留[第三方声明](../THIRD_PARTY.md)。

## Android

1. 安装 JDK 17、Android SDK Platform 35 和 Build Tools 35.0.0。设置 JAVA_HOME 指向 JDK，ANDROID_HOME 指向 SDK。项目直接使用 SDK 命令行工具。
2. 还原 Android 资源后执行 `python android/build.py`。脚本编译 Java、生成 DEX、加入模型和 JNI 库、执行 zipalign 及包体检查。输出 `android/build/EGO-unsigned.apk`。脚本只生成未签名包，不会读取旧项目的证书或安装到设备。
3. 若要试装，请依据 [Android 官方签名指南](https://developer.android.com/studio/publish/app-signing) 使用自己的密钥签名。签名不同的构建不能直接覆盖原应用，先备份本地资料。不要将密钥库或密码放进仓库。
4. 可选 JVM 回归测试使用 [org.json 20250517](https://repo.maven.apache.org/maven2/org/json/json/20250517/) 的 json-20250517.jar。运行 `python android/build.py --test --json-jar ../json-20250517.jar`。这会执行协议、家庭指令、计划、引擎和首页偏好五组测试。历史音频实验另需桌面环境和本机样本，不属于这五组测试。

## iPhone

1. 在支持目标设备的 Mac 和 Xcode 上还原 iOS 资源，打开 `ios/EGO.xcodeproj`。工程使用 Apple SDK，保持 EGO_CROSS 未定义。
2. 选择 EGO target，进入 Signing & Capabilities，选择自己的开发团队和唯一的 Bundle Identifier，保留自动签名。使用自己的 Apple 账号。
3. 连接受信任的 ARM64 iPhone，选择 EGO scheme 和真机，按 Command + R。此静态库只支持 iphoneos。个人团队签名会到期，详见 [Apple 开发账号说明](https://developer.apple.com/help/account/basics/about-your-developer-account/)。

## 验证边界

Windows 端验证过资源还原、未签名 APK 构建和上述五组 JVM 测试。iOS 已验证离线对话逻辑和浏览器模拟，仍需 Xcode 和真机确认。模拟接口无法证明通知送达、真实口音识别、耗电、实拨或在线服务正常。
