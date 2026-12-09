// JNI entry points for com.baduklens.vision.internal.RecognizerNative (see RecognizerNative.kt).
// The result goes back as UTF-8 text (see recognition_text.h), so no Java objects are built here.
#include <jni.h>

#include <exception>
#include <string>

#include <GobanRecogCpp.hpp>

#include "jni_bytes.h"
#include "opencv_setup.h"
#include "recognition_text.h"

namespace {

// Runs the recogniser on the picture. `corners` is null for the automatic search, or 8 numbers
// (see RecognizerNative.kt). No C++ exception may escape into the Java runtime, so all are caught.
std::string run(JNIEnv* env, jbyteArray bgr, jint width, jint height, const jdouble* corners, jint boardSize) {
  jbyte* pixels = env->GetByteArrayElements(bgr, nullptr);
  if (pixels == nullptr) return baduk::failureText("out_of_memory");

  std::string text;
  try {
    baduk::useReferenceArithmetic();
    const auto* image = reinterpret_cast<const uint8_t*>(pixels);
    const GobanRecogResult result = corners == nullptr
        ? recognizeGoban(image, width, height, 0)
        : recognizeGobanWithQuad(image, width, height, 0, corners, boardSize);
    text = baduk::recognitionText(result);
  } catch (const std::exception& e) {
    text = baduk::failureText(std::string("exception: ") + e.what());
  } catch (...) {
    text = baduk::failureText("exception: unknown");
  }
  env->ReleaseByteArrayElements(bgr, pixels, JNI_ABORT);  // JNI_ABORT: the picture was only read
  return text;
}

}  // namespace

extern "C" {

JNIEXPORT jbyteArray JNICALL Java_com_baduklens_vision_internal_RecognizerNative_recognize(
    JNIEnv* env, jobject, jbyteArray bgr, jint width, jint height) {
  if (!baduk::holdsPicture(env, bgr, width, height)) return baduk::toByteArray(env, baduk::failureText("bad_input"));
  return baduk::toByteArray(env, run(env, bgr, width, height, nullptr, 0));
}

JNIEXPORT jbyteArray JNICALL Java_com_baduklens_vision_internal_RecognizerNative_recognizeWithCorners(
    JNIEnv* env, jobject, jbyteArray bgr, jint width, jint height, jdoubleArray corners, jint boardSize) {
  if (!baduk::holdsPicture(env, bgr, width, height) || corners == nullptr || env->GetArrayLength(corners) != 8) {
    return baduk::toByteArray(env, baduk::failureText("bad_input"));
  }
  jdouble quad[8];
  env->GetDoubleArrayRegion(corners, 0, 8, quad);
  return baduk::toByteArray(env, run(env, bgr, width, height, quad, boardSize));
}

}  // extern "C"
