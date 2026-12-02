package com.example.ui.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ClientDeviceEntity
import com.example.data.DeviceAccountStatus
import com.example.data.PlanValidityType
import com.example.system.DeviceHardwareInfo
import com.example.ui.theme.ExpressLimeAccent
import com.example.ui.components.SafeTextToolbarProvider
import com.example.ui.theme.ExpressVioletBright
import com.example.ui.theme.ExpressVioletPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightCardElevated
import com.example.ui.theme.MidnightCardSurface
import com.example.ui.theme.StatusActiveGreen
import com.example.ui.theme.StatusExpiredRed
import com.example.ui.theme.StatusSuspendedSlate
import com.example.ui.theme.StatusWarningAmber
import com.example.ui.theme.TextSecondarySlate
import com.example.viewmodel.SaasPanelUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SaasClientsSection(
    panelState: SaasPanelUiState,
    hardwareInfo: DeviceHardwareInfo,
    onSaveClient: (
        existingId: Long,
        clientName: String,
        activationCode: String,
        macAddress: String,
        planType: PlanValidityType,
        expiresAtMillis: Long,
        isLifetime: Boolean,
        status: DeviceAccountStatus,
        layoutNumber: Int,
        internalNotes: String
    ) -> Unit,
    onDeleteClient: (Long) -> Unit,
    onSendNotice: (targetCode: String, title: String, message: String, category: String) -> Unit
) {
    var editingClient by remember { mutableStateOf<ClientDeviceEntity?>(null) }
    var showClientDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Gerenciar Clientes", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text(
                    text = "Controle de dispositivos, MAC, token de ativação, layout e validade validada no servidor.",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = {
                    editingClient = null
                    showClientDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("add_new_client_button")
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Adicionar Dispositivo")
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (panelState.clients.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Text("Nenhum dispositivo cadastrado nesta conta de revenda.", color = TextSecondarySlate)
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(panelState.clients, key = { it.id }) { client ->
                    ClientDeviceRowCard(
                        client = client,
                        trustedNow = panelState.trustedNowMillis,
                        isThisDevice = client.activationCode.equals(hardwareInfo.activationCode, ignoreCase = true),
                        onEdit = {
                            editingClient = client
                            showClientDialog = true
                        },
                        onDelete = { onDeleteClient(client.id) },
                        onQuickNotify = {
                            onSendNotice(
                                client.activationCode,
                                "Lembrete da sua Conta",
                                "Olá ${client.clientName}, verifique a validade do seu plano no Express Launcher.",
                                "ACCOUNT"
                            )
                        }
                    )
                }
            }
        }
    }

    if (showClientDialog) {
        RegisterClientDialog(
            initialClient = editingClient,
            hardwareInfo = hardwareInfo,
            trustedNowMillis = panelState.trustedNowMillis,
            onSave = { id, name, code, mac, plan, expMs, life, status, layoutNum, notes ->
                onSaveClient(id, name, code, mac, plan, expMs, life, status, layoutNum, notes)
                showClientDialog = false
            },
            onDismiss = { showClientDialog = false }
        )
    }
}

@Composable
private fun ClientDeviceRowCard(
    client: ClientDeviceEntity,
    trustedNow: Long,
    isThisDevice: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onQuickNotify: () -> Unit
) {
    val effectiveStatus = client.resolveEffectiveStatus(trustedNow)
    val statusColor = when (effectiveStatus) {
        DeviceAccountStatus.ACTIVE -> StatusActiveGreen
        DeviceAccountStatus.EXPIRED -> StatusExpiredRed
        DeviceAccountStatus.SUSPENDED -> StatusSuspendedSlate
        DeviceAccountStatus.UNREGISTERED -> StatusWarningAmber
    }
    val online = client.isOnlineNow(trustedNow)
    val validityText = if (client.isLifetime) {
        "Vitalício"
    } else if (client.expiresAtMillis > 0L) {
        SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(client.expiresAtMillis))
    } else {
        "—"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MidnightCardSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isThisDevice) 1.5.dp else 1.dp,
                color = if (isThisDevice) ExpressLimeAccent.copy(alpha = 0.6f) else MidnightBorder,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (online) StatusActiveGreen else TextSecondarySlate.copy(alpha = 0.4f))
                    )
                    Text(
                        text = client.clientName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    if (isThisDevice) {
                        Surface(shape = RoundedCornerShape(999.dp), color = ExpressLimeAccent.copy(alpha = 0.16f)) {
                            Text(
                                text = "ESTE APARELHO",
                                color = ExpressLimeAccent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = effectiveStatus.label.uppercase(),
                        color = statusColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Summary Columns matching prompt: Cliente/Dispositivo, MAC ADDRESS, Token Ativação, Layout, Validade, Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetaChip(label = "TOKEN ATIVAÇÃO", value = client.activationCode, mono = true, modifier = Modifier.weight(1.2f))
                MetaChip(label = "MAC ADDRESS", value = client.macAddress, mono = true, modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetaChip(
                    label = "LAYOUT",
                    value = if (client.assignedLayoutNumber == 4) "Layout 4 (Livre)" else "Layout ${client.assignedLayoutNumber}",
                    modifier = Modifier.weight(1f)
                )
                MetaChip(
                    label = "VALIDADE (${PlanValidityType.fromName(client.planType).label})",
                    value = validityText,
                    modifier = Modifier.weight(1.2f)
                )
            }

            if (client.internalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Obs.: ${client.internalNotes}",
                    color = TextSecondarySlate,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MidnightBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                IconButton(onClick = onQuickNotify) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Enviar aviso", tint = ExpressVioletBright)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Editar cliente", tint = Color.White)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remover cliente", tint = StatusExpiredRed)
                }
            }
        }
    }
}

@Composable
private fun MetaChip(label: String, value: String, mono: Boolean = false, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MidnightCardElevated)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Text(label, color = TextSecondarySlate, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            fontFamily = if (mono) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegisterClientDialog(
    initialClient: ClientDeviceEntity?,
    hardwareInfo: DeviceHardwareInfo,
    trustedNowMillis: Long,
    onSave: (
        existingId: Long,
        clientName: String,
        activationCode: String,
        macAddress: String,
        planType: PlanValidityType,
        expiresAtMillis: Long,
        isLifetime: Boolean,
        status: DeviceAccountStatus,
        layoutNumber: Int,
        internalNotes: String
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val dayMs = 24L * 60L * 60L * 1000L
    var clientName by remember { mutableStateOf(initialClient?.clientName ?: "") }
    var activationCode by remember { mutableStateOf(initialClient?.activationCode ?: "") }
    var macAddress by remember { mutableStateOf(initialClient?.macAddress ?: "") }
    var selectedPlan by remember {
        mutableStateOf(
            initialClient?.let { PlanValidityType.fromName(it.planType) } ?: PlanValidityType.MENSAL
        )
    }
    var manualDaysText by remember {
        val initialDays = if (initialClient != null && !initialClient.isLifetime && initialClient.expiresAtMillis > trustedNowMillis) {
            ((initialClient.expiresAtMillis - trustedNowMillis) / dayMs).coerceAtLeast(1L).toString()
        } else {
            "30"
        }
        mutableStateOf(initialDays)
    }
    var manualDateText by remember {
        val targetMs = initialClient?.expiresAtMillis?.takeIf { it > 0L } ?: (trustedNowMillis + 30 * dayMs)
        mutableStateOf(SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).format(Date(targetMs)))
    }
    var selectedStatus by remember {
        mutableStateOf(
            initialClient?.let { DeviceAccountStatus.fromName(it.manualStatus) } ?: DeviceAccountStatus.ACTIVE
        )
    }
    var selectedLayout by remember { mutableIntStateOf(initialClient?.assignedLayoutNumber ?: 1) }
    var internalNotes by remember { mutableStateOf(initialClient?.internalNotes ?: "") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SafeTextToolbarProvider {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MidnightCardSurface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .border(1.dp, MidnightBorder, RoundedCornerShape(22.dp))
                .testTag("register_client_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialClient == null) stringResource(R.string.panel_register_client_title) else "Editar Cliente / Dispositivo",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Nome do cliente") },
                    placeholder = { Text("Ex.: João Silva — Sala") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_name_input")
                )

                OutlinedTextField(
                    value = activationCode,
                    onValueChange = { activationCode = it.uppercase() },
                    label = { Text("ID de ativação (gerado pelo Launcher)") },
                    placeholder = { Text("EXP-XXXX-XXXX-XXXX") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("client_activation_id_input")
                )

                // Quick helper to populate the current device's real Hardware ID
                OutlinedButton(
                    onClick = {
                        activationCode = hardwareInfo.activationCode
                        macAddress = hardwareInfo.primaryMacDisplay
                        if (clientName.isBlank()) clientName = hardwareInfo.deviceModel
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("use_this_device_id_button")
                ) {
                    Icon(Icons.Rounded.Devices, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar ID deste Aparelho (${hardwareInfo.activationCode})", fontSize = 12.sp)
                }

                OutlinedTextField(
                    value = macAddress,
                    onValueChange = { macAddress = it.uppercase() },
                    label = { Text("MAC Address (opcional)") },
                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Validade de Plano: Mensal, Trimestral, Semestral, Anual, Vitalício + manual prazo/data
                Text("Validade de plano", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        PlanValidityType.MENSAL,
                        PlanValidityType.TRIMESTRAL,
                        PlanValidityType.SEMESTRAL,
                        PlanValidityType.ANUAL,
                        PlanValidityType.VITALICIO,
                        PlanValidityType.MANUAL
                    ).forEach { plan ->
                        FilterChip(
                            selected = selectedPlan == plan,
                            onClick = {
                                selectedPlan = plan
                                plan.durationDays?.let { days ->
                                    manualDaysText = days.toString()
                                    manualDateText = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
                                        .format(Date(trustedNowMillis + days * dayMs))
                                }
                            },
                            label = { Text(plan.label, fontSize = 12.sp) }
                        )
                    }
                }

                if (selectedPlan != PlanValidityType.VITALICIO) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = manualDaysText,
                            onValueChange = { txt ->
                                val digits = txt.filter { it.isDigit() }
                                manualDaysText = digits
                                val d = digits.toLongOrNull()
                                if (d != null && d > 0) {
                                    manualDateText = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
                                        .format(Date(trustedNowMillis + d * dayMs))
                                }
                            },
                            label = { Text("Prazo (dias)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = manualDateText,
                            onValueChange = { manualDateText = it },
                            label = { Text("Data manual (dd/MM/aaaa)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                    }
                }

                // Status do aparelho: Ativo, Suspenso ou Expirado
                Text("Status do aparelho", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        DeviceAccountStatus.ACTIVE,
                        DeviceAccountStatus.SUSPENDED,
                        DeviceAccountStatus.EXPIRED
                    ).forEach { status ->
                        val selected = selectedStatus == status
                        FilterChip(
                            selected = selected,
                            onClick = { selectedStatus = status },
                            label = { Text(status.label, fontSize = 12.sp) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Layout selector (informs API which layout applies to this client)
                Text("Layout (pode informar à API qual layout aplicar por padrão)", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        1 to "Layout 1 (3 Fixos)",
                        2 to "Layout 2 (3 Fixos)",
                        3 to "Layout 3 (3 Fixos)",
                        4 to "Layout 4 (Apps Liberados)"
                    ).forEach { (num, lbl) ->
                        FilterChip(
                            selected = selectedLayout == num,
                            onClick = { selectedLayout = num },
                            label = { Text(lbl, fontSize = 12.sp) }
                        )
                    }
                }

                // Observação interna
                OutlinedTextField(
                    value = internalNotes,
                    onValueChange = { internalNotes = it },
                    label = { Text("Observação interna") },
                    placeholder = { Text("Ex.: Pago dia 10, cobrar no dia 15...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(onClick = onDismiss) { Text("Cancelar") }
                    Spacer(modifier = Modifier.width(10.dp))
                    Button(
                        onClick = {
                            val isLifetime = selectedPlan == PlanValidityType.VITALICIO
                            val parsedManualDate = runCatching {
                                SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR")).parse(manualDateText)?.time
                            }.getOrNull()
                            val computedExpiry = when {
                                isLifetime -> 0L
                                parsedManualDate != null -> parsedManualDate + (23L * 3600_000L)
                                else -> trustedNowMillis + (manualDaysText.toLongOrNull() ?: 30L) * dayMs
                            }
                            onSave(
                                initialClient?.id ?: 0L,
                                clientName,
                                activationCode,
                                macAddress,
                                selectedPlan,
                                computedExpiry,
                                isLifetime,
                                selectedStatus,
                                selectedLayout,
                                internalNotes
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressVioletPrimary),
                        modifier = Modifier.testTag("save_client_button")
                    ) {
                        Text("Salvar Cliente")
                    }
                }
            }
        }
        }
    }
}
