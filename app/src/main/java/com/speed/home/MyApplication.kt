package com.speed.home


import android.app.Application
import com.speed.adv.AdvManager // ⬅️ 导入 speed-adv-wrapper 中的 AdvManager
class MyApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // --------------------------------------------------
        // [调用说明]：AdvManager 初始化
        // --------------------------------------------------
        // 在 Application.onCreate() 中调用 init() 是推荐的做法，
        // 确保 SDK 在整个 App 生命周期内只初始化一次。
        //
        // 参数:
        // 1. context: Application Context
        // 2. customID: 您的客户 ID
        // 3. sdVersion: 您的客户 App 版本号 (或您自己的 SDK 版本号)
        // --------------------------------------------------
        AdvManager.getInstance().init(
            this,
            "VIP001", // 替换为您的真实客户端 ID
            1 // 替换为您的 App 版本号
        )
    }
}