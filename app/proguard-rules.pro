# Pertahankan nomor baris supaya laporan crash bisa dibaca (pakai mapping.txt dari artifact)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Shizuku bertukar objek ini antar-proses lewat namanya
-keep class moe.shizuku.api.BinderContainer { *; }
-keep class moe.shizuku.server.** { *; }
