package com.ravetech.drive.data.bluetooth

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.ravetech.drive.domain.model.DraggyFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data class Connected(val device: BluetoothDevice) : ConnectionState()
}

@Singleton
class DraggySource @Inject constructor(
    private val bluetoothAdapter: BluetoothAdapter?
) {

    private val SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private var socket: BluetoothSocket? = null

    fun stream(device: BluetoothDevice): Flow<DraggyFrame> = callbackFlow<DraggyFrame> {
        _connectionState.value = ConnectionState.Connecting
        var reader: BufferedReader? = null

        try {
            val sock = withContext(Dispatchers.IO) {
                device.createRfcommSocketToServiceRecord(SPP_UUID)
            }
            socket = sock

            withContext(Dispatchers.IO) {
                bluetoothAdapter?.cancelDiscovery()
                sock.connect()
            }

            _connectionState.value = ConnectionState.Connected(device)
            reader = BufferedReader(InputStreamReader(sock.inputStream))

            var lastSpeedKph = 0.0
            var lastTimestamp = System.currentTimeMillis()

            while (true) {
                val line = try {
                    withContext(Dispatchers.IO) { reader.readLine() }
                } catch (e: Exception) {
                    null
                } ?: break

                val frame = parseNmea(line, lastSpeedKph, lastTimestamp)
                if (frame != null) {
                    send(frame)
                    lastSpeedKph = when (frame) {
                        is DraggyFrame.Speed -> frame.kph
                        is DraggyFrame.Position -> frame.speedKph
                    }
                    lastTimestamp = System.currentTimeMillis()
                }
            }
        } catch (e: Exception) {
            // Connection failed or lost — fall through to disconnect
        } finally {
            try {
                reader?.close()
                socket?.close()
            } catch (_: Exception) {}
            socket = null
            _connectionState.value = ConnectionState.Disconnected
        }

        awaitClose {
            try {
                socket?.close()
            } catch (_: Exception) {}
            socket = null
            _connectionState.value = ConnectionState.Disconnected
        }
    }.flowOn(Dispatchers.IO)

    fun disconnect() {
        try {
            socket?.close()
        } catch (_: Exception) {}
        socket = null
        _connectionState.value = ConnectionState.Disconnected
    }

    private fun parseNmea(
        line: String,
        lastSpeedKph: Double,
        lastTimestamp: Long
    ): DraggyFrame? {
        return try {
            when {
                line.startsWith("\$GPVTG") -> parseGpvtg(line)
                line.startsWith("\$GPRMC") -> parseGprmc(line)
                else -> null
            }
        } catch (_: Exception) {
            null
        }
    }

    /** $GPVTG — field[7] = speed in km/h */
    private fun parseGpvtg(line: String): DraggyFrame? {
        val fields = line.split(",")
        if (fields.size < 9) return null
        val kph = fields[7].toDoubleOrNull() ?: return null
        return DraggyFrame.Speed(kph)
    }

    /** $GPRMC — field[7] = speed in knots, field[3/4] = lat, field[5/6] = lon */
    private fun parseGprmc(line: String): DraggyFrame? {
        val fields = line.split(",")
        if (fields.size < 8) return null
        val knots = fields[7].toDoubleOrNull() ?: return null
        val kph = knots * 1.852
        val lat = parseNmeaLatLon(fields[3], fields[4])
        val lon = parseNmeaLatLon(fields[5], fields[6])
        return DraggyFrame.Position(
            speedKph = kph,
            lat = lat,
            lon = lon,
            timestamp = System.currentTimeMillis()
        )
    }

    /** Convert NMEA DDDMM.MMMM + N/S/E/W to decimal degrees */
    private fun parseNmeaLatLon(value: String, direction: String): Double {
        if (value.isEmpty()) return 0.0
        val dotIdx = value.indexOf('.')
        if (dotIdx < 2) return 0.0
        val degreesLen = dotIdx - 2
        val degrees = value.substring(0, degreesLen).toDoubleOrNull() ?: 0.0
        val minutes = value.substring(degreesLen).toDoubleOrNull() ?: 0.0
        val decimal = degrees + minutes / 60.0
        return if (direction == "S" || direction == "W") -decimal else decimal
    }
}
