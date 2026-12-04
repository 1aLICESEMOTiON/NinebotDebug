# iOS 移植（开发中）

此目录提供 iOS 原生 SwiftUI/CoreBluetooth 工程，目标为逐步移植 Android 版 NinebotDebug。当前提交实现 BLE 设备扫描、连接、服务与特征发现及诊断界面。

## 当前未实现

本版本不是完整移植版，不包含 Encryption2 身份认证/临时配对、Keychain 密钥保存、车辆身份读取、固件导入与哈希验证、DIS/TFT OTA/IAP 写入或回滚。当前客户端不会发送 Ninebot 协议命令，也不会修改设备固件。完成这些功能前，不要把该原型用于刷写车辆。

## 用 Xcode 打开与构建

在 macOS 上用 Xcode 打开 `ios/NinebotDebug.xcodeproj`，选择 iPhone 模拟器或实体设备并构建。BLE 扫描需要实体设备。安装到实体设备或导出 IPA 需要在 Xcode 中配置 Apple Developer Team 和签名。此仓库不包含签名证书或配置文件。

命令行模拟器构建示例：

```sh
xcodebuild -project ios/NinebotDebug.xcodeproj -scheme NinebotDebug -sdk iphonesimulator -configuration Debug -derivedDataPath /tmp/NinebotDebugBuild build
```
