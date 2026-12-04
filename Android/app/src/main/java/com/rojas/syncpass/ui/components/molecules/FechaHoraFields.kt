package com.rojas.syncpass.ui.components.molecules

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rojas.syncpass.ui.components.FechaCampo

/** Fecha y hora permanecen separadas en estado, para conservar formato y segundos no editados. */
@Composable
fun FechaHoraFields(
    fecha: String,
    hora: String,
    onFechaChange: (String) -> Unit,
    onHoraChange: (String) -> Unit,
    enabled: Boolean,
    fechaError: String? = null,
    horaError: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        FechaCampo(
            value = fecha,
            onValueChange = onFechaChange,
            label = "Fecha (AAAA-MM-DD) *",
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            error = fechaError,
        )
        FechaCampo(
            value = hora,
            onValueChange = onHoraChange,
            label = "Hora (HH:MM) *",
            modifier = Modifier.fillMaxWidth(),
            hora = true,
            enabled = enabled,
            error = horaError,
        )
    }
}
