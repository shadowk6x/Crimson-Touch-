plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinAndroid) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.googleServices) apply false
    alias(libs.plugins.firebaseCrashlytics) apply false
}

tasks.register("serveSampleRepo") {
    group = "application"
    description = "Serves the declarative sample provider repository on loopback."
    doLast {
        val root = layout.projectDirectory.dir("sample-repo").asFile.canonicalFile.toPath()
        val address = java.net.InetSocketAddress(java.net.InetAddress.getByName("127.0.0.1"), 8765)
        val server = com.sun.net.httpserver.HttpServer.create(address, 0)
        server.createContext("/") { exchange ->
            try {
                if (exchange.requestMethod != "GET") {
                    exchange.sendResponseHeaders(405, -1)
                    return@createContext
                }
                val relative = exchange.requestURI.path.removePrefix("/").ifBlank { "index.json" }
                val target = root.resolve(relative).normalize()
                if (!target.startsWith(root) || !java.nio.file.Files.isRegularFile(target)) {
                    exchange.sendResponseHeaders(404, -1)
                    return@createContext
                }
                val contentType = when (target.fileName.toString().substringAfterLast('.', "").lowercase()) {
                    "json" -> "application/json; charset=utf-8"
                    "html" -> "text/html; charset=utf-8"
                    "txt" -> "text/plain; charset=utf-8"
                    else -> "application/octet-stream"
                }
                val bytes = java.nio.file.Files.readAllBytes(target)
                exchange.responseHeaders.set("Content-Type", contentType)
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            } finally {
                exchange.close()
            }
        }
        server.start()
        println("Paste this URL into Extensions: http://127.0.0.1:8765/index.json")
        println("Press Ctrl+C to stop.")
        try {
            java.util.concurrent.CountDownLatch(1).await()
        } finally {
            server.stop(0)
        }
    }
}
