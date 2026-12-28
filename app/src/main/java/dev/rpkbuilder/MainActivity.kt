package dev.rpkbuilder

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.provider.OpenableColumns
import android.os.Bundle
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

private const val ACTIONS_URL =
    "https://github.com/x1aom1watchs4/des1gner-RPK/actions/workflows/rpk-builder.yml"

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
    var projectUrl by remember { mutableStateOf("") }
    var selectedZipUri by remember { mutableStateOf<Uri?>(null) }
    var selectedZipName by remember { mutableStateOf<String?>(null) }
    var mode by remember { mutableStateOf("Debug") }
    var certificatePem by remember { mutableStateOf("") }
    var privateKeyPem by remember { mutableStateOf("") }
    var showPrivateKey by remember { mutableStateOf(false) }
    var status by remember {
        mutableStateOf("Укажите ZIP-проект и параметры сборки.")
    }
    val zipPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            selectedZipUri = uri
            selectedZipName = runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
            }.getOrNull() ?: "Выбранный ZIP-файл"
            status = "Выбран архив: $selectedZipName. Для передачи архива в удалённую сборку ещё требуется загрузка."
        }
    }
    val parsedProjectUrl = runCatching { Uri.parse(projectUrl.trim()) }.getOrNull()
    val validUrl = parsedProjectUrl?.scheme == "https" &&
        parsedProjectUrl.host != null && parsedProjectUrl.path?.endsWith(".zip", ignoreCase = true) == true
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
                "Сборка выполняется в GitHub Actions с помощью Xiaomi AIoT-toolkit.",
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
                    OutlinedTextField(
                        value = projectUrl,
                        onValueChange = { projectUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Прямая HTTPS-ссылка на ZIP") },
                        placeholder = { Text("https://example.com/project.zip") },
                        singleLine = true
                    )
                    Text(
                        "Архив должен содержать package.json и src/manifest.json. Выбор ZIP работает, но передача выбранного файла в GitHub Actions пока не подключена; удалённая сборка по-прежнему принимает HTTPS-ссылку.",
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
                        if (mode == "Debug") "Debug запускает aiot build."
                        else "Release запускает aiot release и требует сертификат и приватный ключ.",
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
                        "Важно: поля пока работают только внутри экрана приложения. Передача ключа в GitHub Actions ещё не подключена. Не отправляйте приватный ключ в чат и не вставляйте его в публичные репозитории.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("ZIP URL", projectUrl.trim()))
                    status = "Ссылка на ZIP скопирована. Откройте GitHub Actions и запустите workflow в режиме $mode. Выбранный локальный ZIP и PEM-поля пока не передаются в workflow."
                    Toast.makeText(context, "Ссылка на ZIP скопирована", Toast.LENGTH_SHORT).show()
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ACTIONS_URL)))
                },
                enabled = validUrl,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Открыть GitHub Actions")
            }

            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Text(status, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "AIoT-toolkit предназначен для Xiaomi Vela JS-приложений. Поддержка конкретной модели часов зависит от формата прошивки и проекта.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
