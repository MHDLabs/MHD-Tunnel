package com.v2ray.ang.ui.mobile.main

import android.content.BroadcastReceiver
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.Intent
import android.content.IntentFilter
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.v2ray.ang.AppConfig
import com.v2ray.ang.R
import com.v2ray.ang.core.LauncherManager
import com.v2ray.ang.core.MhdSubscriptionManager
import com.v2ray.ang.extension.toast
import com.v2ray.ang.helper.MessageHelper
import com.v2ray.ang.ui.mobile.base.BaseComponentActivity
import com.v2ray.ang.util.LogUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : BaseComponentActivity() {

    private var isRunning by mutableStateOf(false)
    private var subscriptionReady by mutableStateOf(false)
    private var subscriptionLoading by mutableStateOf(true)
    private var receiverRegistered = false

    private val requestVpnPermission =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) startTunnel()
        }

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    private val requestLocalNetworkPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) startTunnel()
            else toast(R.string.mhd_local_network_permission_required)
        }

    private val serviceReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.getIntExtra("key", 0)) {
                AppConfig.MSG_STATE_RUNNING,
                AppConfig.MSG_STATE_START_SUCCESS -> isRunning = true

                AppConfig.MSG_STATE_NOT_RUNNING,
                AppConfig.MSG_STATE_STOP_SUCCESS -> isRunning = false

                AppConfig.MSG_STATE_START_FAILURE -> {
                    isRunning = false
                    val message = intent?.getStringExtra("content")
                    if (!message.isNullOrBlank()) toast(message)
                    else toast(R.string.toast_services_failure)
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        subscriptionReady = MhdSubscriptionManager.hasCachedProfile()
        ContextCompat.registerReceiver(
            this,
            serviceReceiver,
            IntentFilter(AppConfig.BROADCAST_ACTION_ACTIVITY),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true

        lifecycleScope.launch {
            val refreshed = withContext(Dispatchers.IO) {
                MhdSubscriptionManager.refreshSubscription()
            }
            subscriptionReady = withContext(Dispatchers.IO) {
                MhdSubscriptionManager.restoreCachedProfile()
            }
            subscriptionLoading = false
            if (refreshed) {
                LogUtil.i(AppConfig.TAG, "MHD subscription refreshed")
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onResume() {
        super.onResume()
        if (receiverRegistered) {
            MessageHelper.sendMsg2Service(this, AppConfig.MSG_REGISTER_CLIENT, "")
        }
    }

    override fun onDestroy() {
        if (receiverRegistered) {
            MessageHelper.sendMsg2Service(this, AppConfig.MSG_UNREGISTER_CLIENT, "")
            runCatching { unregisterReceiver(serviceReceiver) }
                .onFailure { LogUtil.e(AppConfig.TAG, "Failed to unregister MHD service receiver", it) }
            receiverRegistered = false
        }
        super.onDestroy()
    }

    @Composable
    override fun ScreenContent() {
        BackHandler { moveTaskToBack(false) }
        MhdTunnelScreen(
            isRunning = isRunning,
            isReady = subscriptionReady,
            isLoading = subscriptionLoading,
            onToggle = ::toggleConnection
        )
    }

    private fun toggleConnection() {
        if (isRunning) {
            LauncherManager.stopService(this)
            return
        }

        val permissionIntent = VpnService.prepare(this)
        if (permissionIntent == null) startTunnel()
        else requestVpnPermission.launch(permissionIntent)
    }

    private fun startTunnel() {
        if (!subscriptionReady) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_LOCAL_NETWORK
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestLocalNetworkPermission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            return
        }
        LauncherManager.startService(this)
    }
}

@Composable
private fun MhdTunnelScreen(
    isRunning: Boolean,
    isReady: Boolean,
    isLoading: Boolean,
    onToggle: () -> Unit
) {
    val background = Color(0xFF090B0D)
    val accent = Color(0xFF49F58A)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = background,
            background = background,
            surface = Color(0xFF121715)
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.mhd_brand),
                    color = accent,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 7.sp
                )
                Text(
                    text = stringResource(R.string.mhd_brand_subtitle),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 6.sp
                )
                Spacer(modifier = Modifier.height(72.dp))
                Text(
                    text = when {
                        isRunning -> stringResource(R.string.mhd_connected)
                        isReady -> stringResource(R.string.mhd_disconnected)
                        isLoading -> stringResource(R.string.mhd_subscription_loading)
                        else -> stringResource(R.string.mhd_subscription_unavailable)
                    },
                    color = if (isRunning) accent else Color(0xFF9AA59E),
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(28.dp))
                Button(
                    onClick = onToggle,
                    enabled = isReady,
                    modifier = Modifier.fillMaxWidth().height(58.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = background,
                        disabledContainerColor = Color(0xFF27312B),
                        disabledContentColor = Color(0xFF77827B)
                    )
                ) {
                    Text(
                        text = stringResource(
                            if (isRunning) R.string.mhd_disconnect else R.string.mhd_connect
                        ),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }
        }
    }
}
