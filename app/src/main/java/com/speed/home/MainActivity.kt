package com.speed.home

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.speed.advmanager.AdvManager
import com.speed.home.ui.theme.SpeedHomeTheme

class MainActivity : ComponentActivity() {

    // 1. 定义 AdvManager 实例和日志 TAG
    private lateinit var advManager: AdvManager
    private val TAG = "ADVM"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 2. 打印 SDK 版本
        Log.d(TAG, "AdvManager SDK Version: ${AdvManager.ADVManager_VERSION}")

        // 3. 定义服务回调
        val adCallback = object : AdvManager.AdServiceClientCallback {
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
            }

            override fun onServiceDisconnected() {
                Log.d(TAG, "Callback: onServiceDisconnected() - 服务已断开")
            }
        }

        // 4. 初始化 AdvManager
        // 使用 applicationContext 防止内存泄漏
        // 传入您的客户 ID (例如 "VIP001"，需要与商务或者产品报备申请) 和 SD 版本号 (当前是 1.0 版本，传入 1)
        advManager = AdvManager(applicationContext, adCallback,"VIP001",1)

        // 5. 绑定服务 (App 启动时自动绑定)
        Log.d(TAG, "Binding to AdService...")
        advManager.bind()

        // 6. 设置 您的 UI
        setContent {
            SpeedHomeTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // 将 advManager 实例传递给 UI
                    TestScreen(
                        advManager = advManager,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // 7. 必须在 Activity 销毁时解绑服务，防止内存泄漏
        Log.d(TAG, "Unbinding from AdService...")
        advManager.unbind()
    }
}

/**
 * 包含所有测试按钮的 Composable 界面
 */
@Composable
fun TestScreen(advManager: AdvManager, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AdvManager SDK: ${AdvManager.ADVManager_VERSION}")

        Spacer(Modifier.height(32.dp))

        // --- 播放按钮 (静音) ---
        Button(onClick = {
            Log.d("TestScreen", "Click: Play (Muted)")
            // (x=100, y=100, 宽=300, 高=200, 静音=true)
            advManager.play(100, 100, 300, 200, true)
        }) {
            Text("Play (100, 100) - Muted")
        }

        Spacer(Modifier.height(16.dp))

        // --- 播放按钮 (有声) ---
        Button(onClick = {
            Log.d("TestScreen", "Click: Play (Unmuted)")
            // (x=400, y=400, 宽=300, 高=200, 静音=false)
            advManager.play(0, 0, 600, 400, false)
        }) {
            Text("Play (400, 400) - Unmuted")
        }

        Spacer(Modifier.height(16.dp))

        // --- 隐藏按钮 ---
        Button(onClick = {
            Log.d("TestScreen", "Click: Hide")
            advManager.hide()
        }) {
            Text("Hide")
        }

        Spacer(Modifier.height(16.dp))

        // --- 停止按钮 ---
        Button(onClick = {
            Log.d("TestScreen", "Click: Stop")
            advManager.stop()
        }) {
            Text("Stop")
        }

        Spacer(Modifier.height(16.dp))

        // --- 检查更新按钮 ---
        Button(onClick = {
            Log.d("TestScreen", "Click: Check Update")
            advManager.checkUpdate()
        }) {
            Text("Check Update")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TestScreenPreview() {
    SpeedHomeTheme {
        // 由于 Preview 无法真正实例化 AdvManager，我们只显示一个占位符
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("AdvManager Test UI Preview")
            Button(onClick = {}) { Text("Play (100, 100) - Muted") }
            Spacer(Modifier.height(16.dp))
            Button(onClick = {}) { Text("Hide") }
        }
    }
}