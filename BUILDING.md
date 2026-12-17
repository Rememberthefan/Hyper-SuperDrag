# 从源码构建

在目标版本的 Release 中下载对应源码，或检出同名标签。仓库已包含手势代码、分词头文件与词典、推荐规则和 Gradle Wrapper。构建不依赖系统 APK、原版应用或反编译目录。

## 环境

- JDK 21、Android SDK Platform 37、Build Tools 37.0.0
- Android NDK 26.1.10909125、CMake 3.22.1
- Gradle Wrapper 9.8.1，Python 3.10 或更高版本用于附加测试
- 设置 `JAVA_HOME`、`ANDROID_HOME`，将 JDK 的 `bin` 加入 PATH。Windows 建议使用较短的英文路径。

## 编译与测试

以下命令在项目根目录执行。首次运行需联网下载构建工具和依赖。Windows PowerShell 下把 `./gradlew` 换成 `.\gradlew.bat`。

```sh
./gradlew :bridge:testDebugUnitTest :bridge:assembleRelease -Phyperportal.unsigned=true -Phyperportal.minify=true
python -m unittest discover -s tests -v
```

未签名产物位于 `bridge/build/outputs/apk/release/bridge-release-unsigned.apk`。签名后才能安装。构建脚本沿用上游的 `hyperportal.*` 参数名。

## 使用自己的签名

可以用 Android SDK 的 zipalign 和 apksigner 对未签名 APK 做对齐、签名和验证。也可让 Gradle 使用本机的独立签名目录。

1. 在仓库外建立仅自己可读的目录，放入自己的 `my-release-key.jks` 和 `qianming.txt`。
2. 配置文件共六行。第 1、3、5 行分别为 `ALIAS`、`KEY_PASSWORD`、`KEYSTORE_PASSWORD`，每个名称的下一行放对应值。请勿将密钥或凭据提交到 Git。
3. 将下面命令中的目录替换为本机路径，去掉未签名参数，执行发布构建。

```sh
./gradlew :bridge:assembleRelease -Phyperportal.minify=true -Psuperdrag.signDir=/path/to/private-signing
apksigner verify --verbose --print-certs bridge/build/outputs/apk/release/bridge-release.apk
zipalign -c -P 16 4 bridge/build/outputs/apk/release/bridge-release.apk
```

公开发布版的签名证书 SHA-256 为 `fa28fd54183bd4c47c49fec2b72640761a94c7e16eb796cb279aa94cdbcccde6`。自行签名的 APK 通常不能直接覆盖不同证书签名的同包名应用。请先备份重要数据。

## 代码导航

| 目录 | 职责 |
|---|---|
| `aes/src` | 来源控件识别、手势处理、内容提取和规则 |
| `bridge/src/main/java/com/github/leaf/hyperportal` | 设置、模块入口、系统拖拽栏、中转站和目标分发 |
| `bridge/src/main/java/com/hyperhalo` | 来自 HyperHalo 的动图处理等代码 |
| `bridge/src/main/cpp` | 分词等原生组件 |
| `shared/src` | 跨模块使用的文件命名与日志工具 |
| `bridge/src/test`、`tests` | JVM 测试、独立 Java 检查和 Python 回归测试 |

自动化测试不能替代系统注入、跨应用手势与目标应用预览测试。请在测试设备上验证，使用不含隐私的样本。
