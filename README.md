# 断念

念头起来时，点一次记一次；平静时再看回顾。从「觉察断念」里拆出来的独立安卓软件，两个可以同时安装。

- 包名：`com.duannian.app`，Android 8 以上
- 记录只在手机里，不上传。网络只用来检查更新，可以在设置里关掉

## 更新

- **改文字**：直接改 `app/src/main/assets/duannian.json` 并上传到 `main`，不用打包。手机检查更新时会下载，下次打开生效；格式不对就不用，继续用原来的。
- **改功能**：改 `versionCode` 和 `versionName`，编译正式版，在 GitHub 新建 Release，标签写 `v版本号`，附上安装包。手机会提示有新版本。

## 次数规则

- 点一次大按钮、下拉栏开关或桌面小组件：加 1 次。
- 长按大按钮，或没点过断念就守完 60 秒：加 1 次；提前结束不加。
- 刚点过断念再去守 60 秒、换环境：算同一个念头，不多加。
- 写下念头：单独保存，不加次数。

## 带入旧记录

在「觉察断念」的设置里导出数据，再到「断念 → 设置 → 选择文件」。支持 `.json` 和加密的 `.jdb`。
只取断念次数、场景、写下的念头和收藏的句子。带入是合并，重复带入不会变多。

## 代码在哪里

| 内容 | 位置（`app/src/main/java/com/duannian/app/`） |
|---|---|
| 断念页 | `ui/DuanNianScreen.kt` |
| 回顾页 | `ui/ReviewPage.kt` |
| 设置、备份和带入 | `ui/SettingsScreen.kt` |
| 记录的规则和文件格式 | `data/Records.kt` |
| 下拉栏开关、小组件 | `widget/` |
| 口诀、场景、提示文字 | `app/src/main/assets/duannian.json` |

## 编译

需要 JDK 17 和 Android SDK 34。在 `local.properties` 里写好 `sdk.dir`，然后运行：

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

安装包在 `app/build/outputs/apk/debug`。想换位置，就在 `local.properties` 里加一行 `build.dir=路径`。

正式版（`:app:assembleRelease`）要用自己的签名：在 `keystore/` 里放 `duannian-release.jks`（别名 `duannian`）和 `signing.properties`（写 `storePassword` 和 `keyPassword`）。这个文件夹不进 git，请自己备份好，丢了就不能给已安装的软件升级。

## 图标字体

图标里的“加油”用的是[霞鹜文楷](https://github.com/lxgw/LxgwWenkaiTC)，字体按 SIL Open Font License 1.1 授权。仓库里只有这两个字的图形，没有字体文件。

## 许可

代码按 [MIT 许可证](LICENSE)公开，可以自由使用和修改，保留版权说明就行。
