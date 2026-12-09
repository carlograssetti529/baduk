// Small helpers shared by the JNI files of this folder.
#pragma once

#include <jni.h>

#include <cstddef>
#include <string>

namespace baduk {

// A Java byte[] with a copy of `size` bytes starting at `data`; null if the device is out of memory.
inline jbyteArray toByteArray(JNIEnv* env, const void* data, std::size_t size) {
  const jsize length = static_cast<jsize>(size);
  jbyteArray bytes = env->NewByteArray(length);
  if (bytes != nullptr && length > 0) {
    env->SetByteArrayRegion(bytes, 0, length, static_cast<const jbyte*>(data));
  }
  return bytes;
}

// A Java byte[] holding `text` (UTF-8).
inline jbyteArray toByteArray(JNIEnv* env, const std::string& text) {
  return toByteArray(env, text.data(), text.size());
}

// True if `bgr` holds exactly width * height pixels of 3 bytes (blue, green, red).
inline bool holdsPicture(JNIEnv* env, jbyteArray bgr, jint width, jint height) {
  if (bgr == nullptr || width <= 0 || height <= 0) return false;
  return static_cast<jlong>(width) * height * 3 == static_cast<jlong>(env->GetArrayLength(bgr));
}

}  // namespace baduk
