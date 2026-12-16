# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Myket Billing SDK
-keep class ir.myket.billingclient.** { *; }
-dontwarn ir.myket.billingclient.**

# Cafe Bazaar Poolakey Billing SDK
-keep class ir.cafebazaar.poolakey.** { *; }
-dontwarn ir.cafebazaar.poolakey.**
