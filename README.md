# Svetlo 光径 · Android

一款原生 Android 光路解谜游戏。点按方块使光路顺时针转动 90°，把圆形光源接到菱形灯塔。四个关卡可直接选择，完成后会在设备上保存每一关的最佳步数。

## 运行

用 Android Studio 打开仓库根目录，使用 JDK 17 和 Android SDK 35 同步项目，再运行 `app`。应用支持 Android 6.0（API 23）及以上。

也可以运行 `./gradlew :app:assembleDebug`，生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 项目图片

`images/googleplay.png` 由 Gradle 直接打包为应用资源，在首页右上角的「关于」中展示。
