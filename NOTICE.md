# 来源与许可

Hyper SuperDrag 是独立维护的修改版。修改日期为 **2026 年 12 月 17 日**，维护者为 [Rememberthefan](https://github.com/Rememberthefan)。原作者及贡献者保留各自的著作权。版本差异见 [更新记录](CHANGELOG.md)。

整体衍生作品按 [GNU General Public License v3.0](LICENSE) 分发，适用 GPL 第 3 版。单独文件中已有的 `GPL-3.0-or-later`、MIT、Apache-2.0 等标记及其授予的权利继续保留。本项目按许可证所述不提供担保。

## 直接使用和修改的上游代码

| 上游 | 版本与许可证 | 在本项目中的用途 |
|---|---|---|
| [Leaf-tk / HyperPortal](https://github.com/Leaf-tk/HyperPortal/tree/00382f57fe26b85ed9fced95c4269d4d7e49ecf6) 及贡献者 | [v0.2.5 · GPL v3](https://github.com/Leaf-tk/HyperPortal/blob/00382f57fe26b85ed9fced95c4269d4d7e49ecf6/LICENSE) | 基础工程、来源控件识别、手势、中转站、系统界面拖拽栏、文本处理、设置页和应用规则。主要位置为 `aes/src`、`shared/src` 和 `bridge/src/main/java/com/github/leaf/hyperportal`。|
| [SednaMi / HyperHalo](https://github.com/SednaMi/HyperHalo/tree/227765cff5fcfc2274b43085e47f9bfce1b8d90d) 及贡献者 | [v0.4.1 · GPL v3](https://github.com/SednaMi/HyperHalo/blob/227765cff5fcfc2274b43085e47f9bfce1b8d90d/LICENSE) | 动图提取、反射适配、GIF 编码及相应测试，以及分词、网址提取、文本对象、应用路由与相关测试。主要位置为 `bridge/src/main/java/com/hyperhalo` 和对应测试目录。|

本项目将来源应用接入、拖拽手势和系统端功能合并到单个独立 APK，调整包标识、文件暂存与权限交接，并提供独立配置和构建方式。上游的 Java 命名空间与部分类名为兼容 JNI 和模块入口而保留。应用名称与商标归各自权利人所有。上游作者、手机厂商及适配应用均未被列为本项目的发布者或背书方。

## 其他组件

| 组件 | 用途 | 许可证与声明 |
|---|---|---|
| [yanyiwu / cppjieba](https://github.com/yanyiwu/cppjieba) | C++ 分词、词典和 HMM 模型 | [MIT](LICENSES/cppjieba-MIT.txt) · [上游随附声明](bridge/src/main/cpp/NOTICE) |
| [fxsjy / jieba](https://github.com/fxsjy/jieba) | cppjieba 采用的中文分词项目与数据来源 | [MIT · Sun Junyi](LICENSES/jieba-MIT.txt) |
| [libxposed API](https://github.com/libxposed/api) 与 [Service](https://github.com/libxposed/service) | 模块接口及服务 | [Apache-2.0](LICENSES/Apache-2.0.txt) |
| [AndroidX](https://developer.android.com/jetpack/androidx)、[Compose](https://developer.android.com/compose)、[Miuix](https://github.com/compose-miuix-ui/miuix) | 应用界面及 Android 兼容组件，保留删除图标的文件内声明 | [Apache-2.0](LICENSES/Apache-2.0.txt) |
| [Kotlin](https://github.com/JetBrains/kotlin)、[kotlinx.coroutines](https://github.com/Kotlin/kotlinx.coroutines)、[ZXing](https://github.com/zxing/zxing) | 运行库、异步处理和二维码识别 | [Apache-2.0](LICENSES/Apache-2.0.txt) |
| [Gradle](https://github.com/gradle/gradle) | 构建与随附的 Wrapper | [Apache-2.0](LICENSES/Apache-2.0.txt) |

直接依赖和版本见 [版本目录](gradle/libs.versions.toml) 及 [模块构建文件](bridge/build.gradle.kts)。`DragRules.java` 沿用 HyperPortal 根据 ColorOS 17 控件匹配信息整理出的兼容规则。生成器保留了来源说明。仓库没有随附系统镜像、原始厂商 XML、系统服务 APK 或其反编译目录。

## 公开构建说明

这一系列公开标签按各版开发快照整理。发布时重写了底部光效着色器，右侧光效使用径向渐变，分词图标和背景由 Android XML 绘制。未分发开发阶段用过的两份厂商光效位图及分词位图资源。构建工具只保留独立模块需要的部分，补充了公开源码检查和外部签名目录选项。

每个 [Release](https://github.com/Rememberthefan/Hyper-SuperDrag/releases) 对应一个带构建脚本的源码标签。下载该标签的源码归档即可获得相应代码和许可证。请保留适用的版权和许可声明，继续分发修改版时注明改动和日期，并在分发二进制文件时依 GPL 第 6 条提供对应源码。
