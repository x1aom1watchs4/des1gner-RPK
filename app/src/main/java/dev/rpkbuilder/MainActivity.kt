package dev.rpkbuilder

import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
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
    var mode by remember { mutableStateOf("Debug") }
    var status by remember {
        mutableStateOf("Укажите прямую HTTPS-ссылку на ZIP с проектом Xiaomi Vela JS.")
    }
    val parsedProjectUrl = runCatching { Uri.parse(projectUrl.trim()) }.getOrNull()
    val validUrl = parsedProjectUrl?.scheme == "https" &&
        parsedProjectUrl.host != null && parsedProjectUrl.path?.endsWith(".zip", ignoreCase = true) == true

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
                "Сборка выполняется в GitHub Actions с помощью официального Xiaomi AIoT-toolkit.",
                style = MaterialTheme.typography.bodyMedium
            )

            ElevatedCard {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Default.Archive, null, tint = MaterialTheme.colorScheme.primary)
                    Text("ZIP-проект", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(
                        value = projectUrl,
                        onValueChange = { projectUrl = it },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Прямая HTTPS-ссылка на ZIP") },
                        placeholder = { Text("https://example.com/project.zip") },
                        singleLine = true
                    )
                    Text(
                        "Архив должен содержать package.json и src/manifest.json. Сейчас Actions принимает ZIP по ссылке, а не загружает локальный файл с телефона.",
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
                        else "Release запускает aiot release. Для подписи администратор репозитория должен добавить PEM как защищённые GitHub Environment Secrets.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("ZIP URL", projectUrl.trim()))
                    status = "Ссылка на ZIP скопирована. В GitHub Actions выберите режим $mode, вставьте ссылку и запустите workflow."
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
                "AIoT-toolkit собирает Xiaomi Vela JS-приложения. Это не универсальный формат для всех поколений Mi Band и Redmi Watch. Запускайте Release только для доверенных исходников.",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
