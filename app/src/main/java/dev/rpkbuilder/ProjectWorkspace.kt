package dev.rpkbuilder

import android.content.Context
import android.net.Uri
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Copies a selected Vela project into app-private storage and stages optional PEM
 * signing files there. Nothing is uploaded or written to shared storage.
 */
internal object ProjectWorkspace {
    private const val MAX_ENTRIES = 10_000
    private const val MAX_UNPACKED_BYTES = 500L * 1024L * 1024L

    data class ResultInfo(val projectDir: File, val signingDir: File?)

    fun prepare(
        context: Context,
        archiveUri: Uri,
        mode: String,
        certificatePem: String,
        privateKeyPem: String
    ): ResultInfo {
        val root = File(context.filesDir, "rpk-workspace")
        val staging = File(root, "staging")
        val project = File(root, "project")
        if (staging.exists()) staging.deleteRecursively()
        if (project.exists()) project.deleteRecursively()
        check(staging.mkdirs()) { "Не удалось создать временную папку проекта." }

        try {
            var totalBytes = 0L
            var entries = 0
            context.contentResolver.openInputStream(archiveUri).use { raw ->
                requireNotNull(raw) { "Не удалось открыть выбранный ZIP." }
                ZipInputStream(raw.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_ENTRIES) { "В архиве слишком много файлов." }
                        val name = entry.name.replace('\\\\', '/')
                        require(name.isNotBlank() && !name.startsWith("/") &&
                            name.split('/').none { it == ".." || it.isEmpty() && name != "/" }) {
                            "В архиве найден небезопасный путь: $name"
                        }
                        val target = File(staging, name).canonicalFile
                        require(target.path.startsWith(staging.canonicalPath + File.separator)) {
                            "Путь файла выходит за пределы проекта."
                        }
                        if (entry.isDirectory) {
                            check(target.mkdirs() || target.isDirectory) { "Не удалось создать папку проекта." }
                        } else {
                            target.parentFile?.let { check(it.mkdirs() || it.isDirectory) }
                            target.outputStream().buffered().use { output ->
                                val buffer = ByteArray(32 * 1024)
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    totalBytes += count
                                    require(totalBytes <= MAX_UNPACKED_BYTES) {
                                        "Распакованный проект превышает 500 MiB."
                                    }
                                    output.write(buffer, 0, count)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            val candidates = listOf(staging) + staging.listFiles().orEmpty().filter { it.isDirectory }
            val projectRoot = candidates.firstOrNull {
                File(it, "package.json").isFile && File(it, "src/manifest.json").isFile
            } ?: error("Это не проект Xiaomi Vela: не найдены package.json и src/manifest.json.")

            check(projectRoot.copyRecursively(project, overwrite = true)) {
                "Не удалось подготовить папку проекта."
            }

            var signingDir: File? = null
            if (mode.equals("Release", ignoreCase = true)) {
                require(certificatePem.contains("-----BEGIN CERTIFICATE-----") &&
                    certificatePem.contains("-----END CERTIFICATE-----")) {
                    "Для Release нужен полный сертификат PEM."
                }
                require(privateKeyPem.contains("-----BEGIN ") &&
                    privateKeyPem.contains("PRIVATE KEY-----") &&
                    privateKeyPem.contains("-----END ")) {
                    "Для Release нужен полный приватный ключ PEM."
                }
                val dir = File(project, "sign/release")
                check(dir.mkdirs() || dir.isDirectory) { "Не удалось создать папку подписи." }
                writePrivateFile(File(dir, "certificate.pem"), certificatePem)
                writePrivateFile(File(dir, "private.pem"), privateKeyPem)
                signingDir = dir
            } else if (certificatePem.isNotBlank() || privateKeyPem.isNotBlank()) {
                require(certificatePem.contains("-----BEGIN CERTIFICATE-----") &&
                    certificatePem.contains("-----END CERTIFICATE-----")) {
                    "Проверьте сертификат PEM."
                }
                require(privateKeyPem.contains("-----BEGIN ") &&
                    privateKeyPem.contains("PRIVATE KEY-----") &&
                    privateKeyPem.contains("-----END ")) {
                    "Проверьте приватный ключ PEM."
                }
                val dir = File(project, "sign/debug")
                check(dir.mkdirs() || dir.isDirectory)
                writePrivateFile(File(dir, "certificate.pem"), certificatePem)
                writePrivateFile(File(dir, "private.pem"), privateKeyPem)
                signingDir = dir
            }
            staging.deleteRecursively()
            return ResultInfo(project, signingDir)
        } catch (error: Throwable) {
            staging.deleteRecursively()
            project.deleteRecursively()
            throw error
        }
    }

    private fun writePrivateFile(file: File, value: String) {
        file.writeText(value.trim() + "\\n", Charsets.UTF_8)
        file.setReadable(false, false)
        file.setWritable(false, false)
        file.setReadable(true, true)
        file.setWritable(true, true)
    }
}
