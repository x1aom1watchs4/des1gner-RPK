package dev.rpkbuilder

import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import android.widget.Toast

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
    val context = LocalContext.current
    var selectedZipUri by remember { mutableStateOf<Uri?>(null) }
    var selectedZipName by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf("Debug") }
    var certificatePem by remember { mutableStateOf("") }
    var privateKeyPem by remember { mutableStateOf("") }
    var showPrivateKey by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Выберите ZIP-проект для локальной сборки.") }
    var runtimeStatus by remember { mutableStateOf("Node.js Mobile runtime ещё не проверен.") }
    var runtimeProbeStarted by remember { mutableStateOf(false) }
    var workspaceBusy by remember { mutableStateOf(false) }
    var workspaceStatus by remember { mutableStateOf("Проект ещё не подготовлен.") }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            selectedZipUri = uri
            selectedZipName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull() ?: "Выбранный ZIP-файл"
            status = "Выбран архив: $selectedZipName. Его можно подготовить локально на телефоне."
        }
    }
    val certificateLooksPem = certificatePem.contains("-----BEGIN CERTIFICATE-----") &&
        certificatePem.contains("-----END CERTIFICATE-----")
    val privateKeyLooksPem = privateKeyPem.contains("-----BEGIN ") &&
        privateKeyPem.contains("PRIVATE KEY-----") &&
        privateKeyPem.contains("-----END ")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("RPK Builder")
                        Text("Material You · AIoT-toolkit 2.0.5", style = MaterialTheme.typography.labelSmall)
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
            Text(
                "Локальная подготовка ZIP и PEM доступна. Поддержка запуска AIoT-toolkit проверяется отдельно.",
                style = MaterialTheme.typography.bodyMedium
            )

            ElevatedCard {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Archive, null, tint = MaterialTheme.colorScheme.primary)
                    Text("ZIP-проект", style = MaterialTheme.typography.titleLarge)
                    OutlinedButton(
                        onClick = { zipPicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Archive, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Выбрать ZIP-файл с телефона")
                    }
                    if (selectedZipName != null) {
                        Text("Выбран: $selectedZipName", style = MaterialTheme.typography.bodyMedium)
                        TextButton(onClick = {
                            selectedZipUri = null
                            selectedZipName = null
                        }) { Text("Убрать выбранный файл") }
                    }
                    Text(
                        "Архив должен содержать package.json и src/manifest.json. Нажмите «Подготовить проект локально», чтобы проверить и распаковать его в закрытую папку приложения.",
                        style = MaterialTheme.typography.bodySmall
                    )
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
                    Text(
                        if (mode == "Debug") "Debug будет запускать aiot build после подключения AIoT-toolkit."
                        else "Release будет запускать aiot release после подключения AIoT-toolkit и локальной подписи PEM.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            ElevatedCard {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Security, null, tint = MaterialTheme.colorScheme.primary)
                    Text("Подпись RPK · PEM", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = certificatePem,
                        onValueChange = { certificatePem = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Сертификат PEM") },
                        placeholder = { Text("-----BEGIN CERTIFICATE-----") },
                        minLines = 4,
                        maxLines = 8
                    )
                    Text(
                        if (certificatePem.isBlank()) "Вставьте содержимое файла сертификата."
                        else if (certificateLooksPem) "Формат PEM похож на правильный."
                        else "Не найден полный блок BEGIN/END CERTIFICATE.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (certificatePem.isBlank() || certificateLooksPem) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    OutlinedTextField(
                        value = privateKeyPem,
                        onValueChange = { privateKeyPem = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Приватный ключ PEM") },
                        placeholder = { Text("-----BEGIN PRIVATE KEY-----") },
                        visualTransformation = if (showPrivateKey) VisualTransformation.None else PasswordVisualTransformation(),
                        minLines = 4,
                        maxLines = 8
                    )
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Checkbox(checked = showPrivateKey, onCheckedChange = { showPrivateKey = it })
                        Text("Показать приватный ключ")
                    }
                    Text(
                        if (privateKeyPem.isBlank()) "Вставьте содержимое файла приватного ключа."
                        else if (privateKeyLooksPem) "Блок приватного ключа PEM распознан."
                        else "Проверьте заголовок и окончание PEM-ключа.",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (privateKeyPem.isBlank() || privateKeyLooksPem) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error
                    )
                    Text(
                        "После нажатия «Подготовить проект» PEM-файлы копируются только в закрытую папку приложения. Они не отправляются на сервер. Не отправляйте приватный ключ в чат и не публикуйте его.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = {
                    val archive = selectedZipUri
                    if (archive == null) {
                        workspaceStatus = "Сначала выберите ZIP-проект."
                    } else if (!workspaceBusy) {
                        workspaceBusy = true
                        workspaceStatus = "Проверка архива и копирование в защищённую папку приложения..."
                        Thread {
                            val result = runCatching {
                                ProjectWorkspace.prepare(context, archive, mode, certificatePem, privateKeyPem)
                            }
                            Handler(Looper.getMainLooper()).post {
                                workspaceBusy = false
                                workspaceStatus = result.fold(
                                    onSuccess = { info ->
                                        val signing = info.signingDir?.relativeTo(info.projectDir)?.path
                                        "Проект подготовлен локально: ${info.projectDir.name}. " +
                                            if (signing != null) "PEM-файлы помещены в $signing."
                                            else "Файлы подписи не добавлялись."
                                    },
                                    onFailure = { "Не удалось подготовить проект: ${it.message ?: "ошибка"}" }
                                )
                            }
                        }.apply { name = "rpk-project-prepare"; start() }
                    }
                },
                enabled = !workspaceBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (workspaceBusy) "Подготовка проекта..." else "Подготовить проект локально")
            }
            Text(workspaceStatus, style = MaterialTheme.typography.bodySmall)

            Button(
                onClick = {
                    if (!runtimeProbeStarted) {
                        runtimeProbeStarted = true
                        runtimeStatus = "Запускается встроенный Node.js Mobile. Проверка выполняется один раз за запуск приложения."
                        NodeMobileRuntime.runProbe(context) { result ->
                            Handler(Looper.getMainLooper()).post {
                                runtimeStatus = result.fold(
                                    onSuccess = { "Node.js Mobile работает. Следующий этап — проверить AIoT-toolkit 2.0.5." },
                                    onFailure = { "Ошибка Node.js Mobile: ${it.message ?: "неизвестная ошибка"}. Перезапустите приложение, чтобы повторить проверку." }
                                )
                            }
                        }
                    }
                },
                enabled = !runtimeProbeStarted,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (runtimeProbeStarted) "Node.js уже запускался" else "Проверить локальный Node.js")
            }
            Text(runtimeStatus, style = MaterialTheme.typography.bodySmall)


            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(status, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "ZIP-проект и PEM теперь можно подготовить локально. Сам запуск AIoT-toolkit и создание RPK на Android ещё не подключены.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
