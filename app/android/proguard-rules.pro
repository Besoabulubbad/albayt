# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# A report of a crash, and of an error the app caught and did not expect, is the kind of error and its place in the
# code, and nothing else: the error's own words are taken out before the report is made (tracking plan, rule 12; ADR
# 0048, as amended on 25 December 2026). So those two things must be readable in a release build, or a report says
# nothing at all.
#
# The place in the code: the file and the line of each step.
-keepattributes SourceFile,LineNumberTable
# The kind of error: the report carries the error class's own name as text, which no mapping file can turn back.
-keepnames class * extends java.lang.Throwable
