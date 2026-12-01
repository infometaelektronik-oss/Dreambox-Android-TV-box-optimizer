# Keep Shizuku UserService and AIDL classes
-keep class com.example.shell.ShellUserService { *; }
-keep class com.example.IShellUserService { *; }
-keep class com.example.IShellUserService$** { *; }
-keep class rikka.shizuku.** { *; }
-dontwarn org.bouncycastle.**
-dontwarn org.conscrypt.**
