# What R8 can't work out by itself. Libraries bring their own rules, and our code needs none:
# it uses no reflection. To add a rule, name the class that is looked up by name, not its package.

# The Clerk SDK keeps all of itself, Google Play services and Credential Manager. build.gradle.kts
# leaves its rules out, and these replace them with what it does look up at runtime:
# Retrofit reads the answer's type, ClerkResult<Client, ClerkErrorResponse>, from the interface.
-keep,allowobfuscation,allowshrinking class com.clerk.api.network.serialization.ClerkResult
# Retrofit makes these at runtime. R8 sees no class that implements the ones we never call, and
# without this the app crashes at launch.
-keep,allowobfuscation interface com.clerk.api.network.api.*
# The serializer of that answer is then found through its class.
-keep,allowobfuscation @kotlinx.serialization.Serializable class com.clerk.api.**
# Gson 2.8, which Clerk reads session tokens with, finds a type through these two.
-keep,allowobfuscation,allowshrinking class com.google.gson.reflect.TypeToken
-keep,allowobfuscation,allowshrinking class * extends com.google.gson.reflect.TypeToken
