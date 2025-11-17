

欢迎使用 AdvManager SDK。本指南将引导您如何将 `AdvManager` AAR 包集成到您的 Android 应用程序中，并调用广告服务。

## 📜 SDK 简介

AdvManager SDK 是一个客户端管理器，用于简化与 `AdService`（一个外部 AIDL 服务）的交互。

**核心特性:**

- **AIDL 封装：** 无需关心 AIDL 细节，SDK 已处理所有远程调用。
    
- **自动重连：** 当服务未连接时调用 API（如 `play()`），SDK 会自动尝试绑定服务。
    
- **命令暂存：** 在服务连接成功前，SDK 会保留最后一条发出的指令（如 `play` 或 `hide`），并在连接成功后自动执行。
    

## ⚠️ 重要前提

1. **AAR 文件：** 您应已获取 `advmanager-release.aar` 文件。
    
2. **服务提供方：** 目标OTT设备**必须**安装 `AdService` 的服务提供方 App。SDK 将尝试连接到该 App 的服务。
    
    - 服务包名 (Package): `com.speed.launcer2`
        
    - 服务类名 (Class): `com.speed.launcer2.AdService`
        

---

## 🚀 集成步骤

### 步骤 1：添加 AAR 依赖

1. 将 advmanager-release-v10.aar 文件复制到您 App 模块的 `libs` 目录下 (例如 `YourApp/app/libs/advmanager-release.aar`)。
    
2. 打开您 **app** 模块的 `build.gradle` (或 `build.gradle.kts`) 文件。
    
3. 在 `dependencies` 闭包中添加 AAR 文件的依赖：
    

**如果您使用 Groovy (build.gradle):**

Groovy

```
dependencies {
    // ... 其他依赖
    implementation files('libs/advmanager-release.aar')
}
```

**如果您使用 Kotlin (build.gradle.kts):**

Kotlin

```
dependencies {
    // ... 其他依赖
    implementation(files("libs/advmanager-release.aar"))
}
```

4. 同步您的 Gradle 项目。
    

### 步骤 2：配置 AndroidManifest.xml

为了让您的 App 能够发现并绑定到 `AdService`，您必须在 `AndroidManifest.xml` 中声明查询意图。

在 `<manifest>` 标签下，添加 `<queries>` 标签（如果已有，请在内部添加 `<package>`）：

XML

```
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    ... >

    <queries>
        <package android:name="com.speed.launcer2" />
    </queries>

    <application
        ... >
        <activity ... >
            ...
        </activity>
    </application>

</manifest>
```

---

## 💡 使用指南 (Kotlin 示例)

以下演示如何在 `Activity` 中管理 `AdvManager` 的完整生命周期。

### 步骤 1：声明实例和回调

在您的 `Activity`（例如 `MainActivity.kt`）中，声明 `AdvManager` 实例和日志 `TAG`。

Kotlin

```
import com.speed.advmanager.AdvManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity() {

    private lateinit var advManager: AdvManager
    private val TAG = "ADVM" // 自定义日志标签

    // 2. 实现 AdServiceClientCallback 接口
    private val adCallback = object : AdvManager.AdServiceClientCallback {
        override fun onAdLoaded() {
            Log.d(TAG, "Callback: onAdLoaded() - 广告加载成功")
        }

        override fun onAdFinished() {
            Log.d(TAG, "Callback: onAdFinished() - 广告播放完毕")
        }

        override fun onAdError(errorMessage: String) {
            Log.e(TAG, "Callback: onAdError() - 广告出错: $errorMessage")
        }

        override fun onServiceConnected() {
            Log.d(TAG, "Callback: onServiceConnected() - 服务已连接")
            // 服务连接成功，此时可以安全调用 API
        }

        override fun onServiceDisconnected() {
            Log.d(TAG, "Callback: onServiceDisconnected() - 服务已断开")
            // 服务意外断开（例如 AdService 崩溃）
        }
    }
    
    // ... 见后续步骤 ...
}
```

### 步骤 2：初始化并绑定服务 (onCreate)

在 `Activity` 的 `onCreate` 方法中初始化 `AdvManager` 并调用 `bind()`。

Kotlin

```
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        Log.d(TAG, "AdvManager SDK Version: ${AdvManager.ADVManager_VERSION}")

        // 3. 初始化 AdvManager
        // 使用 applicationContext 防止内存泄漏
        // 传入您的客户 ID (例如 "VIP001"，需要与商务或者产品报备申请) 和 SD 版本号 (当前是 1.0 版本，传入 1)
        advManager = AdvManager(applicationContext, adCallback, "VIP001", 1)

        // 4. 绑定服务 (App 启动时自动绑定)
        Log.d(TAG, "Binding to AdService...")
        advManager.bind()
        
        // ... 加载您的 UI (setContent / setContentView) ...
    }
```

### 步骤 3：调用 API 方法

您可以在任意位置（例如按钮点击事件中）调用 `AdvManager` 的 public API。

Kotlin

```
// 示例：在您的 UI (Compose 或 XML 布局) 中添加一个按钮
val myPlayButton = ... // (获取按钮实例)

myPlayButton.setOnClickListener {
    Log.d("TestScreen", "Click: Play (Muted)")
    
    // (x=100, y=100, 宽=300, 高=200, 静音=true)
    // SDK 会自动处理：如果服务已连接，立即播放；如果未连接，自动绑定并在连接后播放。
    advManager.play(100, 100, 300, 200, true)
}

val myHideButton = ... // (获取按钮实例)
myHideButton.setOnClickListener {
    advManager.hide()
}
```

### 步骤 4：解绑服务 (onDestroy)

为了防止内存泄漏，**必须**在 `Activity` 销毁时调用 `unbind()`。

Kotlin

```
    override fun onDestroy() {
        super.onDestroy()
        // 5. (必须) 在 Activity 销毁时解绑服务
        Log.d(TAG, "Unbinding from AdService...")
        advManager.unbind()
    }
}
```

---

## 📚 API 参考

### 构造函数

AdvManager(Context context, AdServiceClientCallback clientCallback, String CustomID, Integer SDVersion)

AdvManager(Context context, AdServiceClientCallback clientCallback, String CustomID)

- **context**: 建议使用 `applicationContext`。
    
- **clientCallback**: `AdvManager.AdServiceClientCallback` 的实例，用于接收回调，可为 `null`。
    
- **CustomID**: 您的客户 ID (字符串)。
    
- **SDVersion**: 您的 SDK 版本号 (整数)，可选，默认为 0。
    

### 生命周期方法

`void bind()`

- 启动并绑定到 `AdService`。如果已绑定或正在绑定，则无操作。
    
- **建议时机：** `Activity.onCreate()` 或 `Service.onCreate()`。
    

`void unbind()`

- 解绑 `AdService`，并清理所有内部状态和待办命令。
    
- **建议时机：** `Activity.onDestroy()` 或 `Service.onDestroy()`。
    

### 广告控制方法

`void play(int x, int y, int width, int height, boolean isMuted)`

- 在指定位置播放广告。
    
- (x, y): 广告视图左上角坐标。
    
- (width, height): 广告视图宽高。
    
- (isMuted): 是否静音。
    

`void hide()`

- 隐藏当前正在播放的广告视图。
    

`void stop()`

- 停止并移除当前广告（与 `hide` 的区别在于 `stop` 可能会彻底销毁视图）。
    

`void checkUpdate()`

- 通知 `AdService` 检查广告资源更新。
    

### 回调接口 (AdServiceClientCallback)

您需要实现此接口以获取 SDK 和服务的状态。

`void onAdLoaded()`

- 回调：广告素材加载成功。
    

`void onAdFinished()`

- 回调：广告播放完毕。
    

`void onAdError(String errorMessage)`

- 回调：广告播放或加载时出错。
    

`void onServiceConnected()`

- 回调：SDK 成功连接到 `AdService`。
    

`void onServiceDisconnected()`

- 回调：SDK 与 `AdService` 的连接意外断开（例如服务崩溃）。