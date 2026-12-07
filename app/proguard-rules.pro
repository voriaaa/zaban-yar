# قوانین R8 برای نسخه‌ی release
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.zabanyar.app.**$$serializer { *; }
-keepclassmembers class com.zabanyar.app.** { *** Companion; }

# مدل‌های پشتیبان JSON
-keep class com.zabanyar.app.data.backup.** { *; }
# enum ها با valueOf از رشته خوانده می‌شوند
-keepclassmembers enum com.zabanyar.app.** { *; }
