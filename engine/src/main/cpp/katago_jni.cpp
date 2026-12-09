// JNI entry points for com.baduklens.engine.internal.KataGoNative (see KataGoNative.kt).
// Text crosses the boundary as UTF-8 bytes, so nothing depends on Java's "modified UTF-8".
#include <jni.h>

#include <cstddef>
#include <string>

#include "engine_host.h"

namespace {

std::string toString(JNIEnv* env, jbyteArray bytes) {
  if (bytes == nullptr) return {};
  const jsize length = env->GetArrayLength(bytes);
  std::string text(static_cast<std::size_t>(length), '\0');
  if (length > 0) env->GetByteArrayRegion(bytes, 0, length, reinterpret_cast<jbyte*>(&text[0]));
  return text;
}

jbyteArray toByteArray(JNIEnv* env, const std::string& text) {
  const jsize length = static_cast<jsize>(text.size());
  jbyteArray bytes = env->NewByteArray(length);
  if (bytes != nullptr && length > 0) {
    env->SetByteArrayRegion(bytes, 0, length, reinterpret_cast<const jbyte*>(text.data()));
  }
  return bytes;
}

baduk::EngineHost& host() { return baduk::EngineHost::instance(); }

}  // namespace

extern "C" {

JNIEXPORT jboolean JNICALL Java_com_baduklens_engine_internal_KataGoNative_start(
    JNIEnv* env, jobject, jbyteArray configPath, jbyteArray modelPath) {
  return host().start(toString(env, configPath), toString(env, modelPath)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL Java_com_baduklens_engine_internal_KataGoNative_send(
    JNIEnv* env, jobject, jbyteArray line) {
  return host().send(toString(env, line)) ? JNI_TRUE : JNI_FALSE;
}

// Blocks until a response line is ready. Returns null when the engine has stopped.
JNIEXPORT jbyteArray JNICALL Java_com_baduklens_engine_internal_KataGoNative_readResponse(JNIEnv* env, jobject) {
  std::string line;
  return host().readResponse(line) ? toByteArray(env, line) : nullptr;
}

// Blocks until a log line is ready. Returns null when the engine has stopped.
JNIEXPORT jbyteArray JNICALL Java_com_baduklens_engine_internal_KataGoNative_readLog(JNIEnv* env, jobject) {
  std::string line;
  return host().readLog(line) ? toByteArray(env, line) : nullptr;
}

JNIEXPORT void JNICALL Java_com_baduklens_engine_internal_KataGoNative_requestStop(JNIEnv*, jobject) {
  host().requestStop();
}

JNIEXPORT jboolean JNICALL Java_com_baduklens_engine_internal_KataGoNative_isRunning(JNIEnv*, jobject) {
  return host().isRunning() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jbyteArray JNICALL Java_com_baduklens_engine_internal_KataGoNative_lastError(JNIEnv* env, jobject) {
  return toByteArray(env, host().lastError());
}

}  // extern "C"
