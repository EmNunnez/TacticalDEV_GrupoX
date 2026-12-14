@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package cl.duoc.tacticaldev.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cl.duoc.tacticaldev.R
import cl.duoc.tacticaldev.ui.theme.VerdeOk

/**
 * Campo de formulario reutilizable con retroalimentación visual:
 *  - ícono a la izquierda que identifica el campo,
 *  - ícono rojo de error + mensaje (supportingText) cuando la validación falla,
 *  - ícono verde cuando el valor ya fue validado y es correcto,
 *  - ojo para mostrar/ocultar en contraseñas.
 * La validación NO se hace aquí: el mensaje de error viene del ViewModel.
 */
@Composable
fun CampoValidado(
    etiqueta: String,
    valor: String,
    onCambio: (String) -> Unit,
    error: String?,
    icono: ImageVector,
    modifier: Modifier = Modifier.fillMaxWidth(),
    teclado: KeyboardType = KeyboardType.Text,
    esPassword: Boolean = false,
    ayuda: String? = null,
    lineas: Int = 1,
    marcarValido: Boolean = false,
    habilitado: Boolean = true,
    tag: String? = null
) {
    var verTexto by remember { mutableStateOf(false) }
    val mostrarOk = marcarValido && error == null && valor.isNotBlank()
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        label = { Text(etiqueta) },
        leadingIcon = { Icon(icono, contentDescription = null) },
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (esPassword) {
                    IconButton(onClick = { verTexto = !verTexto }) {
                        Icon(
                            if (verTexto) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (verTexto) "Ocultar" else "Mostrar"
                        )
                    }
                }
                AnimatedVisibility(visible = error != null, enter = fadeIn(), exit = fadeOut()) {
                    Icon(Icons.Filled.Error, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                }
                AnimatedVisibility(visible = mostrarOk, enter = fadeIn(), exit = fadeOut()) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Correcto", tint = VerdeOk)
                }
                if (error != null || mostrarOk) Spacer(Modifier.width(12.dp))
            }
        },
        isError = error != null,
        supportingText = (error ?: ayuda)?.let { texto -> { Text(texto) } },
        singleLine = lineas == 1,
        minLines = lineas,
        enabled = habilitado,
        keyboardOptions = KeyboardOptions(keyboardType = teclado),
        visualTransformation = if (esPassword && !verTexto) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = if (tag != null) modifier.testTag(tag) else modifier
    )
}

/** Logo propio de TacticalDEV (vector en res/drawable/logo_tacticaldev.xml). */
@Composable
fun LogoTacticalDev(tamano: Dp = 96.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.logo_tacticaldev),
        contentDescription = "Logo TacticalDEV",
        modifier = modifier.size(tamano)
    )
}
