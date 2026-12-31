# 小白条歌词 NavLyric

LSPosed 模块：播放音乐时，把 HyperOS 底部小白条替换为实时歌词。

## 功能

- 跟随小白条自动反色与透明度
- 逐字高亮、长句滚动、换句动画
- 字号、位置、宽度可调
- 竖屏、横屏分别开关
- 最近任务中切回小白条
- 应用内查看 Hook 与歌词接口状态
- miuix 风格界面（原生控件实现），支持深色模式

## 环境

- HyperOS 4（Android 17），开发机型 REDMI K80
- Root 与支持该系统版本的 LSPosed
- [SuperLyric](https://github.com/HChenX/SuperLyric) 模块（提供歌词）

## 使用

1. 安装 APK，在 LSPosed 启用模块，作用域勾选“系统界面”“系统桌面”和本应用。
2. 启用 SuperLyric，重启手机。
3. 打开应用确认运行状态。

系统界面异常时，在 LSPosed 中停用模块，或进入安全模式处理。

## 构建

Ubuntu 24.04：

```bash
sudo apt-get install openjdk-21-jdk-headless aapt aidl apksigner zipalign dalvik-exchange android-sdk-platform-23
./build.sh
```

## 已知限制

- 最近任务检测依赖桌面的视图类名，系统更新后可能失效。
- 尚无手势过渡动画。

## 许可

本项目：GPL-3.0。`third_party/superlyricapi` 来自 [SuperLyricApi](https://github.com/HChenX/SuperLyricApi)，LGPL-2.1-or-later。

作者：[夜桜侵雪](https://sakurasnow.cn)
