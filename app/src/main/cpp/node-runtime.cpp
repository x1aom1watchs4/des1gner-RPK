#include <jni.h>
#include <string>
#include <vector>
#include <cstdlib>
#include <cstring>
#include "node.h"

extern "C" JNIEXPORT jint JNICALL
Java_dev_rpkbuilder_NodeMobileRuntime_startNode(
        JNIEnv* env,
        jobject /* this */,
        jobjectArray arguments) {
    const jsize count = env->GetArrayLength(arguments);
    std::vector<std::string> storage;
    std::vector<char*> argv;
    storage.reserve(static_cast<size_t>(count));
    argv.reserve(static_cast<size_t>(count));

    for (jsize i = 0; i < count; ++i) {
        auto item = static_cast<jstring>(env->GetObjectArrayElement(arguments, i));
        if (item == nullptr) return 2;
        const char* chars = env->GetStringUTFChars(item, nullptr);
        if (chars == nullptr) return 2;
        storage.emplace_back(chars);
        env->ReleaseStringUTFChars(item, chars);
        env->DeleteLocalRef(item);
    }
    for (auto& value : storage) argv.push_back(value.data());

    return static_cast<jint>(node::Start(count, argv.data()));
}
