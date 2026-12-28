package dev.rpkbuilder

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RpkBuilderTheme { BuilderScreen() } }
    }
}

@Composable
private fun RpkBuilderTheme(content: @Composable () -> Unit) {
    val colorScheme = if (androidx.compose.foundation.isSystemInDarkTheme()) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BuilderScreen() {
    var projectUri by remember { mutableStateOf<Uri?>(null) }
    var projectName by remember { mutableStateOf("Проект не выбран") }
    var mode by remember { mutableStateOf("Debug") }
    var certificateUri by remember { mutableStateOf<Uri?>(null) }
    var keyUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf("Выберите ZIP-проект для начала работы.") }

    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            projectUri = uri
            projectName = uri.lastPathSegment ?: "ZIP-проект выбран"
            status = "Архив выбран. Проверка структуры и сборка появятся в следующем этапе."
        }
    }
    val certPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        certificateUri = it
        if (it != null) status = "Сертификат выбран локально."
    }
    val keyPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        keyUri = it
        if (it != null) status = "Ключ выбран локально. Он не загружается в репозиторий."
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("RPK Builder")
                        Text("Material You · ранняя версия", style = MaterialTheme.typography.labelSmall)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = true, onClick = {}, icon = { Icon(Icons.Default.Archive, null) }, label = { Text("Проект") })
                NavigationBarItem(selected = false, onClick = {}, icon = { Icon(Icons.Default.Build, null) }, label = { Text("Сборка") })
                NavigationBarItem(selected = false, onClick = {}, icon = { Icon(Icons.Default.Security, null) }, label = { Text("Подпись") })
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Соберите свой RPK", style = MaterialTheme.typography.headlineMedium)
            Text("Импорт проекта часов Xiaomi и выбор режима сборки.", style = MaterialTheme.typography.bodyMedium)

            ElevatedCard {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Archive, null, tint = MaterialTheme.colorScheme.primary)
                    Text("ZIP-проект", style = MaterialTheme.typography.titleLarge)
                    Text(projectName, style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = { zipPicker.launch(arrayOf("application/zip", "application/octet-stream")) }) {
                        Text("Выбрать ZIP")
                    }
                }
            }

            ElevatedCard {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Режим сборки", style = MaterialTheme.typography.titleLarge)
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf("Debug", "Release").forEachIndexed { index, value ->
                            SegmentedButton(
                                selected = mode == value,
                                onClick = { mode = value },
                                shape = SegmentedButtonDefaults.itemShape(index, 2)
                            ) { Text(value) }
                        }
                    }
                    if (mode == "Release") {
                        Text("Файлы подписи выбираются с устройства. Не вставляйте ключи в публичные репозитории или логи Actions.", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { certPicker.launch(arrayOf("application/x-pem-file", "text/plain", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (certificateUri == null) "Выбрать сертификат PEM" else "Сертификат выбран")
                        }
                        OutlinedButton(onClick = { keyPicker.launch(arrayOf("application/x-pem-file", "text/plain", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (keyUri == null) "Выбрать приватный ключ PEM" else "Приватный ключ выбран")
                        }
                    }
                }
            }

            Button(
                onClick = { status = "Интерфейс готов. Реальный backend сборки RPK ещё не подключён." },
                enabled = projectUri != null && (mode == "Debug" || (certificateUri != null && keyUri != null)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Подготовить сборку")
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(status, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            Text("Поддержка устройств будет определяться по формату проекта. Не все поколения Mi Band и Redmi Watch используют один формат RPK.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
