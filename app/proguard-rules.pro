# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.kts.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:

#-------------------------------------------------
# JetPack Navigation
# This fixes:
# Caused by: androidx.fragment.app.Fragment$InstantiationException: Unable to instantiate
# fragment androidx.navigation.fragment.NavHostFragment: make sure class name exists
#-------------------------------------------------

# -keepnames class androidx.navigation.fragment.NavHostFragment

# Uncomment this to preserve the line number information for
# debugging stack traces.
# -keepattributes SourceFile, LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
# -renamesourcefileattribute SourceFile

-keepattributes InnerClasses
-keep class **.R$* {
    <fields>;
}

#===================================================================================================
#===================================================================================================
#===================================================================================================

# Gson
-keepclassmembers, allowobfuscation class * {
  @com.google.gson.annotations.SerializedName <fields>;
}

#===================================================================================================
# Retrofit2
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclassmembernames interface * {
    @retrofit2.http.* <methods>;
}

# GitHub API model: field names must match JSON (tag_name, html_url, etc.) for Gson
-keep class com.overklassniy.stankinschedule.core.data.api.GitHubRelease { *; }

#===================================================================================================
# Joda Time
# All the resources are retrieved via reflection, so we need to make sure we keep them
# -keep class joda.R$raw { *; }

# These aren't necessary if including joda-convert, but
# most people aren't, so it's helpful to include it.
-dontwarn org.joda.convert.FromString
-dontwarn org.joda.convert.ToString

# Joda classes use the writeObject special method for Serializable, so
# if it's stripped, we'll run into NotSerializableExceptions.
# https://www.guardsquare.com/en/products/proguard/manual/examples#serializable
-keepnames class * implements java.io.Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    !static !transient <fields>;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

#===================================================================================================
# Optional deps referenced by libraries (R8)
-dontwarn com.gemalto.jp2.**
-dontwarn com.google.re2j.**
-dontwarn org.slf4j.impl.StaticLoggerBinder
# iCal4j 4.x использует java.time.zone.ZoneRulesProvider только на JVM и имеет
# встроенный fallback-режим на Android, где этот класс скрыт в SDK.
-dontwarn java.time.zone.ZoneRulesProvider
#===================================================================================================

#===================================================================================================
# WorkManager / Glance
# WorkManager рефлексивно создаёт InputMerger по имени класса из WorkSpec.
# Glance рендерит каждый виджет через SessionWorker, поэтому без keep-правила
# в release-сборке виджеты могут навсегда оставаться на загрузочном layout.
#===================================================================================================
-keep class * extends androidx.work.InputMerger {
    <init>();
}

#===================================================================================================
# Sentry
# Сохраняем атрибуты для корректной трассировки стека в краш-репортах.
# Proguard mapping загружается автоматически через Sentry Gradle plugin.
#===================================================================================================
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile

# Отсутствующие классы из транзитивных зависимостей Sentry (Groovy/Ivy/XStream)
-dontwarn com.thoughtworks.xstream.**
-dontwarn java.beans.**
-dontwarn org.apache.ivy.**
