// JNI entry points for the app's "second look" at the stones (see internal/SecondLook.kt):
//
//   flatten     cuts the board out of the photo and straightens it (a "flat board")
//   readStones  reads the stones of a flat board and says how sure it is about every point
//
// Both call the recogniser's own diagnostic functions (GobanRecogTestBridge.hpp), so the stones are
// judged by exactly the same code as in a normal read. Kotlin can change the flat board between the
// two calls, for example repair its contrast (internal/ContrastRepair.kt).
#include <jni.h>

#include <exception>
#include <string>
#include <vector>

#include <opencv2/core.hpp>
#include <opencv2/geometry.hpp>  // getPerspectiveTransform (OpenCV 5 keeps it here, not in imgproc)

#include <GobanRecogTestBridge.hpp>

#include "jni_bytes.h"
#include "opencv_setup.h"

namespace {

// The measures of a flat board. They must be the same as SP and PAD in gobanrecog/gr_constants.h
// and as SPACING and PAD in internal/FlatBoard.kt.
constexpr int kSpacing = 32;  // pixels between two neighbouring grid lines
constexpr int kPad = 48;      // pixels between the outermost lines and the picture's edge

int sideFor(int boardSize) { return 2 * kPad + (boardSize - 1) * kSpacing; }

bool isBoardSize(int lines) { return lines >= 2 && lines <= 19; }

// The 3x3 matrix that takes a grid point (column, row) to its place in the picture, from the
// picture places of the grid's four corners (top-left, top-right, bottom-right, bottom-left).
void gridToPicture(const jdouble* corners, int boardSize, double* matrix9) {
  const float last = static_cast<float>(boardSize - 1);
  const cv::Point2f onGrid[4] = {{0.f, 0.f}, {last, 0.f}, {last, last}, {0.f, last}};
  cv::Point2f inPicture[4];
  for (int k = 0; k < 4; ++k) {
    inPicture[k] = cv::Point2f(static_cast<float>(corners[2 * k]), static_cast<float>(corners[2 * k + 1]));
  }
  const cv::Mat matrix = cv::getPerspectiveTransform(onGrid, inPicture);  // 3x3, double
  for (int i = 0; i < 9; ++i) matrix9[i] = matrix.at<double>(i / 3, i % 3);
}

}  // namespace

extern "C" {

// Returns side * side * 3 bytes (blue, green, red), or null if the input is unusable.
JNIEXPORT jbyteArray JNICALL Java_com_baduklens_vision_internal_RecognizerNative_flatten(
    JNIEnv* env, jobject, jbyteArray bgr, jint width, jint height, jdoubleArray corners, jint boardSize) {
  if (!baduk::holdsPicture(env, bgr, width, height) || !isBoardSize(boardSize)) return nullptr;
  if (corners == nullptr || env->GetArrayLength(corners) != 8) return nullptr;
  jdouble quad[8];
  env->GetDoubleArrayRegion(corners, 0, 8, quad);

  jbyte* pixels = env->GetByteArrayElements(bgr, nullptr);
  if (pixels == nullptr) return nullptr;

  const int side = sideFor(boardSize);
  std::vector<unsigned char> flat;
  bool done = false;
  try {  // no C++ exception may escape into the Java runtime
    baduk::useReferenceArithmetic();
    double matrix[9];
    double unused[9];
    gridToPicture(quad, boardSize, matrix);
    flat.resize(static_cast<std::size_t>(side) * side * 3);
    const int made = gobanrecog::testbridge::stones_rectify(
        reinterpret_cast<const unsigned char*>(pixels), width, height, matrix, boardSize, flat.data(), unused);
    done = made == side;
  } catch (const std::exception&) {
    done = false;
  } catch (...) {
    done = false;
  }
  env->ReleaseByteArrayElements(bgr, pixels, JNI_ABORT);  // JNI_ABORT: the picture was only read
  return done ? baduk::toByteArray(env, flat.data(), flat.size()) : nullptr;
}

// Returns the recogniser's JSON text (rows, confidence, confidence_legacy, margins - read by
// internal/StoneReadingText.kt), or null if the input is unusable.
JNIEXPORT jbyteArray JNICALL Java_com_baduklens_vision_internal_RecognizerNative_readStones(
    JNIEnv* env, jobject, jbyteArray flatBoard, jint boardSize) {
  if (flatBoard == nullptr || !isBoardSize(boardSize)) return nullptr;
  const int side = sideFor(boardSize);
  if (static_cast<jlong>(side) * side * 3 != static_cast<jlong>(env->GetArrayLength(flatBoard))) return nullptr;

  jbyte* pixels = env->GetByteArrayElements(flatBoard, nullptr);
  if (pixels == nullptr) return nullptr;

  std::string json;
  bool done = false;
  try {
    baduk::useReferenceArithmetic();
    json = gobanrecog::testbridge::stones_stage_json(
        reinterpret_cast<const unsigned char*>(pixels), side, side, nullptr, boardSize);
    done = true;
  } catch (const std::exception&) {
    done = false;
  } catch (...) {
    done = false;
  }
  env->ReleaseByteArrayElements(flatBoard, pixels, JNI_ABORT);
  return done ? baduk::toByteArray(env, json) : nullptr;
}

}  // extern "C"
