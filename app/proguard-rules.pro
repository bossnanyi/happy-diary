# Gson 通过反射读写数据模型与备份结构，release 混淆时必须保留字段名，
# 否则旧版 JSON / WebDAV 备份将无法兼容。
-keep class com.java.myapplication.data.model.** { *; }
-keep class com.java.myapplication.data.webdav.BackupData { *; }
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.gson.**
