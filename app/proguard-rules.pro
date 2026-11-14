# R8 / ProGuard Optimization & Obfuscation Rules for BSS Assistant (Audit V3)

-allowaccessmodification
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*

# 1. Keep Android System Entry Points (Activity & BroadcastReceivers)
-keep class com.example.bsstimer.MainActivity { *; }
-keep class com.example.bsstimer.AlarmReceiver { *; }
-keep class com.example.bsstimer.BootReceiver { *; }

# 2. Keep Data Models (SharedPreferences & Gear Goals structures)
-keep class com.example.bsstimer.model.** { *; }

# 3. Preserve Jetpack Compose annotations and metadata
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
