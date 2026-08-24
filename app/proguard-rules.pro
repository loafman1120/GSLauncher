# 智牛桌面 proguard 规则

# DeviceAdminReceiver 必须保留（系统通过反射实例化）
-keep class top.loafman.GSLauncher.KioskAdminReceiver { *; }

# Dhizuku UserService 由 Dhizuku 进程反射实例化，必须保留
-keep class top.loafman.GSLauncher.DhizukuAdminService { *; }

# 内嵌的 Dhizuku 官方客户端源码（MIT），反射/序列化依赖其完整类名
-keep class com.rosan.dhizuku.** { *; }
