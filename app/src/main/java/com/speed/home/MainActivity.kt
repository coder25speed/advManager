package com.speed.home

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts // ⬅️ 新增导入
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.speed.adv.AdvManager
import com.speed.adv.AdvManagerCallback
import com.speed.home.ui.theme.SpeedHomeTheme

class MainActivity : ComponentActivity(), AdvManagerCallback {

    private val TAG = "MainActivity_Demo"
    private val advManager = AdvManager.getInstance()
    private var serviceStatus by mutableStateOf("未连接")

    // --------------------------------------------------
    // [新增] 1. 定义一个“待执行”的播放请求
    // --------------------------------------------------
    // 用于保存用户点击“播放”但尚未授权时的请求。
    // 授权成功后，我们会执行这个 lambda。
    private var pendingAdRequest: (() -> Unit)? = null

    // --------------------------------------------------
    // [新增] 2. 注册一个用于“悬浮窗权限”的回调启动器
    // --------------------------------------------------
    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            // 当用户从设置页返回时，无论是否授权，这里都会被调用
            Log.d(TAG, "从悬浮窗设置页返回")

            // 再次检查权限
            if (Settings.canDrawOverlays(this)) {
                Log.i(TAG, "悬浮窗权限已获取！")
                Toast.makeText(this, "权限已获取", Toast.LENGTH_SHORT).show()

                // 【关键】执行之前被“挂起”的播放请求
                pendingAdRequest?.invoke()
                pendingAdRequest = null // 执行完毕后清空
            } else {
                Log.w(TAG, "悬浮窗权限被拒绝！")
                Toast.makeText(this, "未获取悬浮窗权限，无法播放广告", Toast.LENGTH_LONG).show()
                pendingAdRequest = null // 用户拒绝，清空请求
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Log.d(TAG, "onCreate")
        advManager.registerCallback(this)

        setContent {
            SpeedHomeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AdControlScreen(
                        status = serviceStatus,
                        // ⬇️ [修改] 将“检查权限”的逻辑传递给 UI
                        onPlayClick = {
                            checkPermissionAndPlay()
                        },
                        onHideClick = {
                            Log.d("DemoUI", "点击 [隐藏广告]")
                            advManager.hide()
                        },
                        onStopClick = {
                            Log.d("DemoUI", "点击 [停止广告]")
                            advManager.stop()
                        },
                        onCheckUpdateClick = {
                            Log.d("DemoUI", "点击 [策略更新]")
                            Toast.makeText(this, "已发送策略更新请求...", Toast.LENGTH_SHORT).show()
                            advManager.checkUpdate()
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy")
        advManager.unregisterCallback(this)
    }

    // --------------------------------------------------
    // [新增] 3. 检查权限并播放的方法
    // --------------------------------------------------
    private fun checkPermissionAndPlay() {
        Log.d(TAG, "检查悬浮窗权限...")

        // 定义一个标准的播放动作
        val playAction = {
            Log.d(TAG, "执行播放动作")
            // (x, y, width, height, isMuted)
            advManager.play(50, 50, 800, 600, false)
        }

        // 检查权限
        if (Settings.canDrawOverlays(this)) {
            // ------------------
            // [情况 A]：已有权限
            // ------------------
            Log.i(TAG, "已有悬浮窗权限，直接播放。")
            playAction()
        } else {
            // ------------------
            // [情况 B]：没有权限
            // ------------------
            Log.w(TAG, "没有悬浮窗权限，正在请求...")
            Toast.makeText(this, "需要悬浮窗权限才能播放", Toast.LENGTH_LONG).show()

            // 1. 将播放动作“挂起”
            pendingAdRequest = playAction

            // 2. 引导用户去设置页
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent) // 启动我们注册的 ActivityResultLauncher
        }
    }

    // --- AdvManagerCallback 回调 (保持不变) ---

    override fun onServiceConnected() {
        Log.i(TAG, "回调: [onServiceConnected] - 广告服务已连接")
        runOnUiThread {
            serviceStatus = "已连接"
            Toast.makeText(this, "广告服务已连接", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onServiceDisconnected() {
        Log.e(TAG, "回调: [onServiceDisconnected] - 广告服务已断开")
        runOnUiThread {
            serviceStatus = "已断开"
            Toast.makeText(this, "广告服务已断开", Toast.LENGTH_LONG).show()
        }
    }

    override fun onAdLoaded() {
        Log.i(TAG, "回调: [onAdLoaded] - 广告加载成功")
        runOnUiThread {
            Toast.makeText(this, "回调: 广告加载成功", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onAdFinished() {
        Log.i(TAG, "回调: [onAdFinished] - 广告播放完毕")
        runOnUiThread {
            Toast.makeText(this, "回调: 广告播放完毕", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onAdError(message: String) {
        Log.e(TAG, "回调: [onAdError] - $message")
        runOnUiThread {
            // BadTokenException 也会触发 onAdError，这是正常的
            Toast.makeText(this, "回调: 广告错误: $message", Toast.LENGTH_LONG).show()
        }
    }
}

/**
 * Compose UI 界面 (修改版)
 * 接收 Lambda 函数作为点击事件
 */
@Composable
fun AdControlScreen(
    status: String,
    onPlayClick: () -> Unit,
    onHideClick: () -> Unit,
    onStopClick: () -> Unit,
    onCheckUpdateClick: () -> Unit
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("AdvManager SHOW", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))

        Text("服务状态: $status", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(32.dp))

        // ⬇️ [修改] Button onClick 现在调用传递进来的 onPlayClick
        Button(onClick = onPlayClick) {
            Text("播放广告 (Play)")
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ⬇️ [修改] Button onClick 现在调用传递进来的 onHideClick
        Button(onClick = onHideClick) {
            Text("隐藏广告 (Hide)")
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ⬇️ [修改] Button onClick 现在调用传递进来的 onStopClick
        Button(onClick = onStopClick) {
            Text("停止广告 (Stop)")
        }
        Spacer(modifier = Modifier.height(16.dp))

        // ⬇️ [修改] Button onClick 现在调用传递进来的 onCheckUpdateClick
        Button(onClick = onCheckUpdateClick) {
            Text("统计更新 (Check Update)")
        }
    }
}