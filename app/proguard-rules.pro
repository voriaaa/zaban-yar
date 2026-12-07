# قوانین R8 (در حال حاضر minify خاموش است)
-keepattributes *Annotation*, InnerClasses
-keep,includedescriptorclasses class com.zabanyar.app.**$$serializer { *; }
-keepclassmembers class com.zabanyar.app.** { *** Companion; }
