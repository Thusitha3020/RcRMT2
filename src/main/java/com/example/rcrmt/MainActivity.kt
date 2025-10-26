package com.example.rcrmt

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CrisisAlert
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.rcrmt.ui.theme.RcRMTTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var bluetoothController: BluetoothController

    private val requestBluetoothPermissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val allPermissionsGranted = permissions.entries.all { it.value }
        if (!allPermissionsGranted) {
            // You can show a message to the user that permissions are required.
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bluetoothController = BluetoothController(this)
        enableEdgeToEdge()

        val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.ACCESS_FINE_LOCATION)
        } else {
            arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN, Manifest.permission.ACCESS_FINE_LOCATION)
        }
        requestBluetoothPermissions.launch(permissionsToRequest)

        setContent {
            RcRMTTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    RCControllerScreen(modifier = Modifier.padding(innerPadding), bluetoothController)
                }
            }
        }
    }
}

@Composable
fun RCControllerScreen(modifier: Modifier = Modifier, bluetoothController: BluetoothController) {
    val connectionStatus by bluetoothController.connectionStatus.collectAsState()
    val discoveredDevices by bluetoothController.discoveredDevices.collectAsState()
    var showDeviceDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    DisposableEffect(Unit) {
        bluetoothController.startDiscovery()
        onDispose {
            bluetoothController.stopDiscovery()
        }
    }

    if (showDeviceDialog) {
        DeviceSelectionDialog(
            devices = discoveredDevices,
            onDeviceSelected = { device ->
                scope.launch {
                    bluetoothController.connect(device.first)
                }
                showDeviceDialog = false
            },
            onDismiss = { showDeviceDialog = false }
        )
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color(0xFF0D1117)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Header()
                Spacer(modifier = Modifier.height(16.dp))
                ConnectionStatus(connectionStatus) { showDeviceDialog = true }
                Spacer(modifier = Modifier.height(32.dp))
                DirectionalControls(bluetoothController)
                Spacer(modifier = Modifier.height(16.dp))
                VehicleControls(bluetoothController)
                Spacer(modifier = Modifier.height(16.dp))
                SignalStrengthIndicator(discoveredDevices.firstOrNull()?.second)
            }
            Text(
                text = stringResource(R.string.copyright),
                color = Color.Gray,
                fontSize = 12.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
            )
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun DeviceSelectionDialog(
    devices: List<Pair<BluetoothDevice, Int>>,
    onDeviceSelected: (Pair<BluetoothDevice, Int>) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.select_a_device)) },
        text = {
            LazyColumn {
                items(devices) { device ->
                    Text(
                        text = "${device.first.name ?: stringResource(R.string.unknown_device)} (${device.second} dBm)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onDeviceSelected(device) }
                            .padding(16.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

@Composable
fun Header() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = stringResource(R.string.rc_car_controller), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(text = stringResource(R.string.professional_remote_control), color = Color.Gray, fontSize = 16.sp)
    }
}

@Composable
fun ConnectionStatus(connectionStatus: String, onConnect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(connectionStatus, color = Color.White, fontWeight = FontWeight.Bold)
            Text(stringResource(R.string.tap_to_connect), color = Color.Gray)
        }
        Button(
            onClick = onConnect,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF008CBA)),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(stringResource(R.string.connect), color = Color.White)
        }
    }
}

@Composable
fun DirectionalControls(bluetoothController: BluetoothController) {
    TitledBox(stringResource(R.string.directional_controls)) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ControlButton(icon = Icons.Default.ArrowUpward, text = stringResource(R.string.forward)) {
                if (it) bluetoothController.sendCommand('F') else bluetoothController.sendCommand('f')
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlButton(icon = Icons.AutoMirrored.Filled.ArrowBack, text = stringResource(R.string.left)) {
                    if (it) bluetoothController.sendCommand('L') else bluetoothController.sendCommand('l')
                }
                ControlButton(icon = Icons.AutoMirrored.Filled.ArrowForward, text = stringResource(R.string.right)) {
                    if (it) bluetoothController.sendCommand('R') else bluetoothController.sendCommand('r')
                }
            }
            ControlButton(icon = Icons.Default.ArrowDownward, text = stringResource(R.string.backward)) {
                if (it) bluetoothController.sendCommand('B') else bluetoothController.sendCommand('b')
            }
        }
    }
}

@Composable
fun VehicleControls(bluetoothController: BluetoothController) {
    TitledBox(stringResource(R.string.vehicle_controls)) {
        val buttonModifier = Modifier.width(100.dp).height(60.dp)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                VehicleControlButton(icon = Icons.Default.TurnLeft, text = stringResource(R.string.left), modifier = buttonModifier) {
                    if (it) bluetoothController.sendCommand('X') else bluetoothController.sendCommand('x')
                }
                VehicleControlButton(icon = Icons.Default.CrisisAlert, text = stringResource(R.string.hazard), modifier = buttonModifier) {
                    if (it) bluetoothController.sendCommand('V') else bluetoothController.sendCommand('v')
                }
                VehicleControlButton(icon = Icons.Default.TurnRight, text = stringResource(R.string.right), modifier = buttonModifier) {
                    if (it) bluetoothController.sendCommand('Y') else bluetoothController.sendCommand('y')
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                VehicleControlButton(icon = Icons.Default.LocalParking, text = stringResource(R.string.parking), modifier = buttonModifier) {
                    if (it) bluetoothController.sendCommand('P') else bluetoothController.sendCommand('p')
                }
                VehicleControlButton(icon = Icons.Default.Lightbulb, text = stringResource(R.string.headlight), modifier = buttonModifier) {
                    if (it) bluetoothController.sendCommand('U') else bluetoothController.sendCommand('u')
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                VehicleControlButton(
                    icon = Icons.Default.Campaign,
                    text = stringResource(R.string.horn),
                    modifier = buttonModifier
                ) {
                    if (it) bluetoothController.sendCommand('W') else bluetoothController.sendCommand('w')
                }
            }
        }
    }
}

@Composable
fun SignalStrengthIndicator(rssi: Int?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "Signal Strength", color = Color.Gray)
        Text(
            text = rssi?.let { "$it dBm" } ?: "N/A",
            color = when {
                rssi == null -> Color.Gray
                rssi > -70 -> Color.Green
                rssi > -85 -> Color.Yellow
                else -> Color.Red
            },
            fontWeight = FontWeight.Bold
        )
    }
}


@Composable
fun TitledBox(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF161B22), RoundedCornerShape(12.dp)).padding(16.dp)
    ) {
        Text(text = title, color = Color.Gray, fontSize = 12.sp)
        Spacer(modifier = Modifier.height(8.dp))
        content()
    }
}

@Composable
fun ControlButton(icon: ImageVector, text: String, modifier: Modifier = Modifier, onStateChange: (Boolean) -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        onStateChange(isPressed)
    }

    Button(
        onClick = { /* Handled by interaction source */ },
        modifier = modifier.size(width = 100.dp, height = 60.dp),
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
        interactionSource = interactionSource
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = text, tint = Color.White)
            Text(text, color = Color.White, fontSize = 12.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ColorButton(text: String, color: Color? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color ?: Color(0xFF21262D)),
        modifier = Modifier.size(width = 72.dp, height = 40.dp)
    ) {
        Text(text, fontSize = 12.sp, maxLines = 1)
    }
}

@Composable
fun VehicleControlButton(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    onStateChange: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        onStateChange(isPressed)
    }

    Button(
        onClick = { /* Handled by interaction source */ },
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = if (isPressed) Color.DarkGray else Color(0xFF21262D)),
        modifier = modifier,
        interactionSource = interactionSource
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(icon, contentDescription = text, tint = Color.White)
            Text(text, color = Color.White, fontSize = 12.sp, maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0D1117)
@Composable
fun RCControllerScreenPreview() {
    val context = LocalContext.current
    RcRMTTheme {
        RCControllerScreen(bluetoothController = BluetoothController(context))
    }
}
