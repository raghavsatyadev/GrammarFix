# Release R8 rules. Libraries ship their own consumer rules; these cover what they cannot see.

# llama.cpp's JNI code (llamaAndroid/src/main/cpp/grammarfix_llama.cpp) binds by symbol name to the
# native methods of LlamaNative (Java_io_github_raghavsatyadev_grammarfix_llama_LlamaNative_nativeXxx),
# so that class and its native methods must keep their names. Nothing else in the llama package is
# looked up from native code (the C++ only calls FindClass on java/lang/IllegalStateException), so
# the rest of it can be shrunk and optimised normally.
-keepclasseswithmembers,includedescriptorclasses class io.github.raghavsatyadev.grammarfix.llama.LlamaNative {
    native <methods>;
}

-renamesourcefileattribute SourceFile

-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
