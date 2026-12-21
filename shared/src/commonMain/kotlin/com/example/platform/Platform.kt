package com.example.platform

enum class AppOs {
    WINDOWS,
    LINUX,
    MACOS,
    OTHER
}

expect fun currentOs(): AppOs
expect fun platformName(): String
expect fun appDataDirPath(): String
expect fun appLog(tag: String, message: String, isError: Boolean = false)
expect fun base64Decode(input: String): ByteArray
expect fun base64Encode(input: ByteArray): String
expect fun openUrlInBrowser(url: String): Boolean
expect fun openFolderInFileManager(path: String): Boolean
