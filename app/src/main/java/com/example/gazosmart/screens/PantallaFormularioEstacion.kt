package com.example.gazosmart.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.gazosmart.*

@Composable
fun PantallaFormularioEstacion(
    gasolineraIdEditar: Int?,
    onGuardadoExitoso: (Int) -> Unit,
    onCancelar: () -> Unit,
    onMostrarMensaje: (String) -> Unit
) {
    val estacionExistente = remember(gasolineraIdEditar) {
        gasolineraIdEditar?.let { GasolineraRepository.obtenerGasolineraPorId(it) }
    }
    val esEdicion = estacionExistente != null

    var nombre by remember { mutableStateOf(estacionExistente?.nombre ?: "") }
    var marca by remember { mutableStateOf(estacionExistente?.marca ?: "") }
    var direccion by remember { mutableStateOf(estacionExistente?.direccion ?: "") }
    var municipio by remember { mutableStateOf(estacionExistente?.municipio ?: "") }
    var precioRegularTexto by remember { mutableStateOf(estacionExistente?.precioRegular?.toString() ?: "") }
    var precioPremiumTexto by remember { mutableStateOf(estacionExistente?.precioPremium?.toString() ?: "") }
    var precioDieselTexto by remember { mutableStateOf(estacionExistente?.precioDiesel?.toString() ?: "") }
    var desvioIdaTexto by remember { mutableStateOf(estacionExistente?.distanciaDesvioIdaKm?.toString() ?: "0.0") }
    var activa by remember { mutableStateOf(estacionExistente?.activa ?: true) }

    var errorValidacion by remember { mutableStateOf<String?>(null) }

    val capacidadLlenaEnAlta = !esEdicion &&
            GasolineraRepository.cantidadGasolineras >= GasolineraRepository.MAX_GASOLINERAS

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (esEdicion) {
                "Modificar Gasolinera #${estacionExistente!!.id}"
            } else {
                "Registrar Nueva Gasolinera (${GasolineraRepository.cantidadGasolineras}/${GasolineraRepository.MAX_GASOLINERAS})"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Los campos marcados con (*) son obligatorios. Debe ingresar al menos un combustible con precio mayor que 0. La distancia corresponde al desvío manual de ida respecto a su ruta habitual.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (capacidadLlenaEnAlta) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = "Capacidad agotada: el arreglo de gasolineras ya tiene ${GasolineraRepository.MAX_GASOLINERAS}/${GasolineraRepository.MAX_GASOLINERAS} elementos. Elimine una estación antes de registrar otra.",
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        errorValidacion?.let { mensaje ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Text(
                    text = mensaje,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        OutlinedTextField(
            value = nombre,
            onValueChange = { nombre = it; errorValidacion = null },
            label = { Text("Nombre de la estación *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = marca,
            onValueChange = { marca = it },
            label = { Text("Marca (opcional, ej. Pemex, Mobil, G500)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = direccion,
            onValueChange = { direccion = it; errorValidacion = null },
            label = { Text("Dirección *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = municipio,
            onValueChange = { municipio = it; errorValidacion = null },
            label = { Text("Municipio *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()

        Text(
            text = "Precios por litro en MXN (deje vacío si no vende ese combustible):",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = precioRegularTexto,
            onValueChange = { precioRegularTexto = it; errorValidacion = null },
            label = { Text("Precio Gasolina Regular (MXN/L)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = precioPremiumTexto,
            onValueChange = { precioPremiumTexto = it; errorValidacion = null },
            label = { Text("Precio Gasolina Premium (MXN/L)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = precioDieselTexto,
            onValueChange = { precioDieselTexto = it; errorValidacion = null },
            label = { Text("Precio Diésel (MXN/L)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider()

        OutlinedTextField(
            value = desvioIdaTexto,
            onValueChange = { desvioIdaTexto = it; errorValidacion = null },
            label = { Text("Distancia de desvío manual de ida (km >= 0) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Estación activa en operación",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "Las estaciones inactivas se excluyen de rankings y recomendaciones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = activa,
                onCheckedChange = { activa = it }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancelar,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancelar")
            }

            Button(
                onClick = {
                    val error = GasolineraRepository.validarDatosGasolinera(
                        nombre = nombre,
                        direccion = direccion,
                        municipio = municipio,
                        precioRegularTexto = precioRegularTexto,
                        precioPremiumTexto = precioPremiumTexto,
                        precioDieselTexto = precioDieselTexto,
                        desvioTexto = desvioIdaTexto
                    )
                    if (error != null) {
                        errorValidacion = error
                        onMostrarMensaje(error)
                        return@Button
                    }

                    val reg = precioRegularTexto.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val prem = precioPremiumTexto.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val die = precioDieselTexto.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
                    val desvio = desvioIdaTexto.trim().toDouble()

                    if (esEdicion) {
                        val res = GasolineraRepository.actualizarGasolinera(
                            id = estacionExistente!!.id,
                            nombre = nombre,
                            marca = marca,
                            direccion = direccion,
                            municipio = municipio,
                            precioRegular = reg,
                            precioPremium = prem,
                            precioDiesel = die,
                            distanciaDesvioIdaKm = desvio,
                            activa = activa
                        )
                        res.onSuccess { actualizada ->
                            onMostrarMensaje("Estación #${actualizada.id} actualizada sin duplicar registro.")
                            onGuardadoExitoso(actualizada.id)
                        }.onFailure { e ->
                            errorValidacion = e.message
                            onMostrarMensaje(e.message ?: "Error al actualizar")
                        }
                    } else {
                        val res = GasolineraRepository.agregarGasolinera(
                            nombre = nombre,
                            marca = marca,
                            direccion = direccion,
                            municipio = municipio,
                            precioRegular = reg,
                            precioPremium = prem,
                            precioDiesel = die,
                            distanciaDesvioIdaKm = desvio,
                            activa = activa,
                            esDatoSemilla = false
                        )
                        res.onSuccess { creada ->
                            onMostrarMensaje("Estación '${creada.nombre}' registrada con ID #${creada.id}.")
                            onGuardadoExitoso(creada.id)
                        }.onFailure { e ->
                            errorValidacion = e.message
                            onMostrarMensaje(e.message ?: "No fue posible registrar la estación.")
                        }
                    }
                },
                enabled = !capacidadLlenaEnAlta,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (esEdicion) "Guardar cambios" else "Registrar")
            }
        }
    }
}
