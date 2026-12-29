# 断念

念头起来时，点一次记一次；平静时再看回顾。

- 包名：`com.duannian.app`，Android 8 以上
- 记录只在手机里，不上传。网络只用来检查更新，可以在设置里关掉


## 次数规则

- 点一次大按钮、下拉栏开关或桌面小组件：加 1 次。
- 长按大按钮，或没点过断念就守完 60 秒：加 1 次；提前结束不加。
- 刚点过断念再去守 60 秒、换环境：算同一个念头，不多加。
- 写下念头：单独保存，不加次数。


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


## 图标字体

图标里的“加油”用的是[霞鹜文楷](https://github.com/lxgw/LxgwWenkaiTC)，字体按 SIL Open Font License 1.1 授权。仓库里只有这两个字的图形，没有字体文件。

## 许可

代码按 [MIT 许可证](LICENSE)公开，可以自由使用和修改，保留版权说明就行。
