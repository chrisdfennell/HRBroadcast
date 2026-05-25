package com.hrbroadcast.wear.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothGattServer
import android.bluetooth.BluetoothGattServerCallback
import android.bluetooth.BluetoothGattService
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.AdvertiseData
import android.bluetooth.le.AdvertisingSet
import android.bluetooth.le.AdvertisingSetCallback
import android.bluetooth.le.AdvertisingSetParameters
import android.bluetooth.le.BluetoothLeAdvertiser
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import android.util.Log
import com.hrbroadcast.shared.BleHeartRateProfile
import java.util.concurrent.CopyOnWriteArraySet

/**
 * BLE peripheral exposing the standard Heart Rate Service. Bikes scan for
 * service 0x180D and subscribe to notifications on 0x2A37.
 *
 * Caller owns lifecycle: call [start] from a foreground service, [stop] when done.
 * All BLE APIs require BLUETOOTH_CONNECT + BLUETOOTH_ADVERTISE at runtime (API 31+).
 */
@SuppressLint("MissingPermission")
class HeartRateGattServer(
    private val context: Context,
    private val onClientCountChanged: (Int) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val tag = "HrGattServer"
    private val btManager: BluetoothManager =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager

    private var gattServer: BluetoothGattServer? = null
    private var advertiser: BluetoothLeAdvertiser? = null
    private var measurementChar: BluetoothGattCharacteristic? = null

    private val subscribers = CopyOnWriteArraySet<BluetoothDevice>()

    fun start(): Boolean {
        val adapter = btManager.adapter
        if (adapter == null || !adapter.isEnabled) {
            onError("Bluetooth is off")
            return false
        }
        advertiser = adapter.bluetoothLeAdvertiser
        if (advertiser == null) {
            onError("This device cannot advertise as a BLE peripheral")
            return false
        }

        gattServer = btManager.openGattServer(context, serverCallback) ?: run {
            onError("Failed to open GATT server")
            return false
        }
        // addService() is async; advertising starts from onServiceAdded so a bike
        // that connects fast doesn't see an empty GATT server.
        gattServer?.addService(buildService())
        return true
    }

    fun stop() {
        try { advertiser?.stopAdvertisingSet(advertisingSetCallback) } catch (_: Exception) {}
        try { gattServer?.close() } catch (_: Exception) {}
        advertiser = null
        gattServer = null
        measurementChar = null
        subscribers.clear()
        onClientCountChanged(0)
    }

    fun notifyHeartRate(bpm: Int) {
        val server = gattServer ?: return
        val char = measurementChar ?: return
        val payload = BleHeartRateProfile.encodeMeasurement(bpm)

        for (device in subscribers) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    server.notifyCharacteristicChanged(device, char, false, payload)
                } else {
                    @Suppress("DEPRECATION")
                    char.value = payload
                    @Suppress("DEPRECATION")
                    server.notifyCharacteristicChanged(device, char, false)
                }
            } catch (e: SecurityException) {
                Log.w(tag, "notify failed for $device: ${e.message}")
            }
        }
    }

    private fun buildService(): BluetoothGattService {
        val service = BluetoothGattService(
            BleHeartRateProfile.HEART_RATE_SERVICE,
            BluetoothGattService.SERVICE_TYPE_PRIMARY,
        )

        val measurement = BluetoothGattCharacteristic(
            BleHeartRateProfile.HEART_RATE_MEASUREMENT,
            BluetoothGattCharacteristic.PROPERTY_NOTIFY,
            0,
        ).apply {
            addDescriptor(
                BluetoothGattDescriptor(
                    BleHeartRateProfile.CLIENT_CHAR_CONFIG,
                    BluetoothGattDescriptor.PERMISSION_READ or BluetoothGattDescriptor.PERMISSION_WRITE,
                )
            )
        }
        service.addCharacteristic(measurement)
        measurementChar = measurement

        // Body sensor location — read-only, "Wrist". Not required, but some clients ask.
        val location = BluetoothGattCharacteristic(
            BleHeartRateProfile.BODY_SENSOR_LOCATION,
            BluetoothGattCharacteristic.PROPERTY_READ,
            BluetoothGattCharacteristic.PERMISSION_READ,
        )
        service.addCharacteristic(location)
        return service
    }

    private fun startAdvertising() {
        // Force legacy 1M PHY + scannable connectable so older fitness equipment
        // (which only scans for legacy advertisements) can see and connect to us.
        val params = AdvertisingSetParameters.Builder()
            .setLegacyMode(true)
            .setConnectable(true)
            .setScannable(true)
            .setInterval(AdvertisingSetParameters.INTERVAL_HIGH)
            .setTxPowerLevel(AdvertisingSetParameters.TX_POWER_HIGH)
            .setPrimaryPhy(BluetoothDevice.PHY_LE_1M)
            .setSecondaryPhy(BluetoothDevice.PHY_LE_1M)
            .build()

        // 31-byte advertise packet: flags (3) + 128-bit HR service UUID (18) +
        // appearance (4) = 25 bytes. Name goes in scan response.
        val data = AdvertiseData.Builder()
            .addServiceUuid(ParcelUuid(BleHeartRateProfile.HEART_RATE_SERVICE))
            .build()

        val scanResponse = AdvertiseData.Builder()
            .setIncludeDeviceName(true)
            .build()

        try {
            advertiser?.startAdvertisingSet(
                params,
                data,
                scanResponse,
                null,
                null,
                advertisingSetCallback,
            )
        } catch (e: SecurityException) {
            onError("Advertise permission denied: ${e.message}")
        }
    }

    private val advertisingSetCallback = object : AdvertisingSetCallback() {
        override fun onAdvertisingSetStarted(
            advertisingSet: AdvertisingSet?,
            txPower: Int,
            status: Int,
        ) {
            Log.i(tag, "advSet started txPower=$txPower status=$status")
            if (status != ADVERTISE_SUCCESS) {
                onError("Advertising failed (status $status)")
            }
        }

        override fun onAdvertisingSetStopped(advertisingSet: AdvertisingSet?) {
            Log.i(tag, "advSet stopped")
        }

        override fun onAdvertisingEnabled(
            advertisingSet: AdvertisingSet?,
            enable: Boolean,
            status: Int,
        ) {
            Log.i(tag, "advSet enabled=$enable status=$status")
        }
    }

    private val serverCallback = object : BluetoothGattServerCallback() {
        override fun onConnectionStateChange(device: BluetoothDevice, status: Int, newState: Int) {
            Log.i(tag, "conn state device=$device status=$status newState=$newState")
            if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                subscribers.remove(device)
                onClientCountChanged(subscribers.size)
            }
        }

        override fun onServiceAdded(status: Int, service: BluetoothGattService) {
            Log.i(tag, "service added status=$status uuid=${service.uuid}")
            if (status == BluetoothGatt.GATT_SUCCESS) {
                startAdvertising()
            } else {
                onError("GATT service add failed (status $status)")
            }
        }

        override fun onCharacteristicReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int,
            characteristic: BluetoothGattCharacteristic,
        ) {
            Log.i(tag, "char read uuid=${characteristic.uuid} offset=$offset device=$device")
            val server = gattServer ?: return
            if (characteristic.uuid == BleHeartRateProfile.BODY_SENSOR_LOCATION) {
                val full = byteArrayOf(BleHeartRateProfile.BODY_SENSOR_LOCATION_WRIST)
                val slice = if (offset >= full.size) byteArrayOf() else full.copyOfRange(offset, full.size)
                server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
            } else {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
            }
        }

        override fun onDescriptorReadRequest(
            device: BluetoothDevice, requestId: Int, offset: Int,
            descriptor: BluetoothGattDescriptor,
        ) {
            Log.i(tag, "desc read uuid=${descriptor.uuid} offset=$offset device=$device")
            val server = gattServer ?: return
            if (descriptor.uuid == BleHeartRateProfile.CLIENT_CHAR_CONFIG) {
                val value = if (subscribers.contains(device)) {
                    BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                } else {
                    BluetoothGattDescriptor.DISABLE_NOTIFICATION_VALUE
                }
                val slice = if (offset >= value.size) byteArrayOf() else value.copyOfRange(offset, value.size)
                server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, slice)
            } else {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_FAILURE, offset, null)
            }
        }

        override fun onDescriptorWriteRequest(
            device: BluetoothDevice, requestId: Int, descriptor: BluetoothGattDescriptor,
            preparedWrite: Boolean, responseNeeded: Boolean, offset: Int, value: ByteArray,
        ) {
            Log.i(tag, "desc write uuid=${descriptor.uuid} value=${value.joinToString { "%02x".format(it) }} device=$device")
            val server = gattServer ?: return
            if (descriptor.uuid == BleHeartRateProfile.CLIENT_CHAR_CONFIG) {
                val enabling = value.contentEquals(BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                if (enabling) {
                    subscribers.add(device)
                } else {
                    subscribers.remove(device)
                }
                onClientCountChanged(subscribers.size)
            }
            if (responseNeeded) {
                server.sendResponse(device, requestId, BluetoothGatt.GATT_SUCCESS, offset, value)
            }
        }
    }
}
