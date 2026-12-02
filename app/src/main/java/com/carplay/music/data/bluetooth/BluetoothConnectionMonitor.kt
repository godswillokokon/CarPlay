package com.carplay.music.data.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Observes adapter power, runtime permission, bonded devices, and best-effort
 * A2DP / ACL connection to a phone. Head-unit A2DP sink APIs are not public;
 * ACL + A2DP profile connected devices cover most OEM stacks.
 */
class BluetoothConnectionMonitor(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private val bluetoothManager =
        appContext.getSystemService(BluetoothManager::class.java)

    private val _state = MutableStateFlow<BluetoothConnectionState>(resolveState())
    val state: StateFlow<BluetoothConnectionState> = _state.asStateFlow()

    private val aclConnectedAddresses = linkedSetOf<String>()
    private var a2dpProxy: BluetoothProfile? = null
    private var started = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> refresh()
                BluetoothDevice.ACTION_ACL_CONNECTED -> {
                    intent.bluetoothDevice()?.address?.let { aclConnectedAddresses.add(it) }
                    refresh()
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                    intent.bluetoothDevice()?.address?.let { aclConnectedAddresses.remove(it) }
                    refresh()
                }
                BluetoothDevice.ACTION_BOND_STATE_CHANGED -> refresh()
                ACTION_A2DP_CONNECTION_STATE_CHANGED -> refresh()
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (profile == BluetoothProfile.A2DP) {
                a2dpProxy = proxy
                refresh()
            }
        }

        override fun onServiceDisconnected(profile: Int) {
            if (profile == BluetoothProfile.A2DP) {
                a2dpProxy = null
                refresh()
            }
        }
    }

    fun start() {
        if (started) return
        started = true
        val filter = IntentFilter().apply {
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
            addAction(ACTION_A2DP_CONNECTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        bindA2dpProxy()
        refresh()
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { appContext.unregisterReceiver(receiver) }
        val adapter = bluetoothManager?.adapter
        a2dpProxy?.let { proxy ->
            runCatching { adapter?.closeProfileProxy(BluetoothProfile.A2DP, proxy) }
        }
        a2dpProxy = null
    }

    fun refresh() {
        scope.launch {
            val next = withContext(Dispatchers.Default) { resolveState() }
            _state.value = next
        }
    }

    fun hasConnectPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.BLUETOOTH_CONNECT,
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun bindA2dpProxy() {
        if (!hasConnectPermission()) return
        val adapter = bluetoothManager?.adapter ?: return
        runCatching {
            adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP)
        }
    }

    @SuppressLint("MissingPermission")
    private fun resolveState(): BluetoothConnectionState {
        if (bluetoothManager == null ||
            !appContext.packageManager.hasSystemFeature(PackageManager.FEATURE_BLUETOOTH)
        ) {
            return BluetoothConnectionState.Unsupported
        }
        if (!hasConnectPermission()) {
            return BluetoothConnectionState.PermissionRequired
        }

        return runCatching {
            val adapter = bluetoothManager.adapter
                ?: return@runCatching BluetoothConnectionState.Unsupported
            val enabled = runCatching { adapter.isEnabled }.getOrDefault(false)
            if (!enabled) {
                return@runCatching BluetoothConnectionState.AdapterOff
            }

            val a2dpAddresses = connectedA2dpAddresses()
            // OEM stacks often SecurityException on bondedDevices even after a soft grant.
            val bonded = runCatching { adapter.bondedDevices }.getOrNull().orEmpty()
            val paired = bonded.map { device ->
                val address = device.address.orEmpty()
                BluetoothDeviceInfo(
                    name = device.friendlyName(),
                    address = address,
                    isConnected = address in a2dpAddresses || address in aclConnectedAddresses,
                )
            }.sortedWith(
                compareByDescending<BluetoothDeviceInfo> { it.isConnected }
                    .thenBy { it.name.lowercase() },
            )

            val connected = paired.firstOrNull { it.isConnected }
                ?: a2dpAddresses.firstOrNull()?.let { address ->
                    BluetoothDeviceInfo(name = address, address = address, isConnected = true)
                }

            BluetoothConnectionState.Ready(
                pairedDevices = paired,
                connectedDevice = connected,
            )
        }.getOrDefault(BluetoothConnectionState.Unsupported)
    }

    @SuppressLint("MissingPermission")
    private fun connectedA2dpAddresses(): Set<String> {
        val proxy = a2dpProxy ?: return emptySet()
        return runCatching {
            proxy.connectedDevices
                .orEmpty()
                .mapNotNull { it.address }
                .toSet()
        }.getOrDefault(emptySet())
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.friendlyName(): String {
        val raw = runCatching { name }.getOrNull()?.trim().orEmpty()
        return raw.ifEmpty { address ?: "Unknown device" }
    }

    private fun Intent.bluetoothDevice(): BluetoothDevice? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
    }

    companion object {
        /** Same action string as BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED. */
        private const val ACTION_A2DP_CONNECTION_STATE_CHANGED =
            "android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED"
    }
}
