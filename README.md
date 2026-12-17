<p align="center"><img src="design/icons/g-sunset-shelf.svg" alt="Hyper SuperDrag" width="92" /></p>

# Hyper SuperDrag

**长按一段话或一张图，拖到应用图标上分享，或放进中转站稍后再用。**

[下载 v1.0.2](https://github.com/Rememberthefan/Hyper-SuperDrag/releases/tag/v1.0.2)　·　[更新记录](CHANGELOG.md)　·　[应用与识别规则清单](docs/应用与识别规则.md)　·　[从源码构建](BUILDING.md)　·　[来源与许可](NOTICE.md)

> 这里是 v1.0.2 的历史源码，桌面名称为「超级拖放」。日常使用建议查看[当前版本](https://github.com/Rememberthefan/Hyper-SuperDrag/releases/latest)。

这是一个面向小米 HyperOS 4 的独立 LSPosed 模块，基于 [Leaf-tk / HyperPortal](https://github.com/Leaf-tk/HyperPortal) 与 [SednaMi / HyperHalo](https://github.com/SednaMi/HyperHalo) 修改。一个 APK 即可运行，保留系统自带的应用扩展服务。

## 可以怎么用

| 想做的事 | 操作 |
|---|---|
| 从聊天里摘出几个词 | 长按文字，拖到「文本分词」，点选或滑选后复制、搜索或分享。识别到网址、快递单号、购物口令或 BV 号时，还会根据已安装的应用推荐操作。 |
| 保存一张动图 | 等图片加载后长按，拖到「保存」。模块优先提取原始动图，部分特殊格式可以转换为 GIF。 |
| 在抖音中分享图片 | 长按评论区图片，向屏幕底部拖动，在「抖音」图标上松手。先核对缩略图，再决定是否发送。 |
| 跨应用暂存 | 把内容拖到「存入中转站」，随后可从中转站再次拖出。在「设置 → 中转站方式」中选择侧边栏或超级岛。 |
| 自定义拖拽栏 | 在「设置 → 拖拽目标与置顶」中调整顺序、隐藏不常用的入口。可另设手势黑名单和长按时长。 |

## 安装与启用

| 项目 | 要求 |
|---|---|
| 主要适配环境 | 小米 HyperOS 4、Android 17、arm64-v8a |
| 安装下限 | Android 14。能安装不代表所有系统版本均能正常注入。 |
| 模块环境 | Root、支持 API 102 的 LSPosed 框架 |
| 独立包名 | `dev.dragshare.fusion` · 版本号 3 |

1. 从 [Releases](https://github.com/Rememberthefan/Hyper-SuperDrag/releases) 下载所需版本的 APK，核对同版 SHA-256 后安装。无需替换系统应用。两个上游应用可以保留，建议避免同时启用处理同一手势的模块。
2. 在 LSPosed 中启用「超级拖放」，选择**系统框架**、**系统界面**和要开始长按的来源应用。例如从抖音取图时，勾选 `com.ss.android.ugc.aweme`。只接收分享的应用通常无需勾选。
3. 保存作用域后自行重启设备。打开模块首页确认运行状态。若提示等待来源应用连接，进入已勾选的应用长按一次，再回首页查看。
4. 第一次可用一张普通图片测试。长按约 0.8 秒，保持按住并向屏幕底部拖动。如果没有反应，先检查作用域、手势黑名单、长按时长和横屏设置。

相同包名和签名的独立版可以覆盖升级，更新后需重新加载模块。上游应用的设置与中转站数据不会自动迁移。要停用时，先导出重要文件，在 LSPosed 中关闭模块后自行重启。

## 已知限制与排查

保留了 **149 个应用包的 2,107 条专用规则**，包括 999 条文字规则和 1,026 条图片规则。推荐作用域共 174 项，包含系统组件。这些数字描述代码范围，未逐个应用完成真机测试。

中转站和拖拽阴影可能只显示第一帧。请用相册检查保存的文件能否播放。若来源只提供静态预览或接收方重新编码，动画仍可能丢失。当前不支持保留实况照片的视频部分。

如果抖音分享页仍是占位图，可直接返回模块首页查看「最近一次抖音分享」。

| 首页状态 | 含义与下一步 |
|---|---|
| 已准备，等待抖音读取 | 文件已准备好，暂未记录到抖音打开它。确认使用了拖拽栏里的抖音图标。 |
| 抖音已打开文件 | 抖音取得了文件句柄。若预览仍异常，请记录这一行的格式、尺寸和大小。 |
| 图片读取失败 | 等图片完全加载后再试，或先拖到「保存」检查本地文件。 |

这项检测不能确认预览成功或消息已发送。排查时无需实际发给联系人。

## 权限与隐私

- 模块会在已选作用域中读取手势命中的文字、图片或文件信息。仅勾选需要的应用，避免拖动验证码、付款信息或隐私图片。
- 应用包查询用于枚举可接收分享或搜索的目标。处理远程图片或打开网络链接时，可能访问相应服务。选择第三方目标后，数据会交给该应用处理。
- 中转站最多保留 100 项，重要内容请另存。卸载设置应用后，系统界面进程下的暂存目录可能保留，请先从中转站清理。
- 反馈问题时请提供系统、模块及相关应用版本、操作步骤和可复现结果。请遮挡账号、联系人和聊天内容。

## 致谢与开源

感谢 **Leaf-tk** 和 **SednaMi** 及两项目的贡献者。HyperPortal 提供基础工程、控件识别、拖拽栏和中转站。HyperHalo 提供动图提取与 GIF 编码，以及分词、链接解析和应用路由。中文分词还使用了 [cppjieba](https://github.com/yanyiwu/cppjieba)。

本项目为独立社区修改版，按 [GNU GPL v3](LICENSE) 发布。上游版本、具体文件、第三方声明、公开重构差异和修改日期见 [NOTICE.md](NOTICE.md)。各上游作者及相关厂商均未被列为本项目的发布者。

<details>
<summary>English overview</summary>

Hyper SuperDrag is an independent LSPosed module for Xiaomi HyperOS 4. Long-press text, images or animated stickers, then drag them to an installed app or keep them in the transfer dock. It combines code from HyperPortal and HyperHalo. Install the standalone arm64 APK, enable the module for the Android framework, System UI and selected source apps, then reboot. The original system service can stay installed. See [build instructions](BUILDING.md) and [attribution](NOTICE.md).

</details>
