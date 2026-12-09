#include "opencv_setup.h"

#include <opencv2/core/utility.hpp>

namespace baduk {

// On Intel/AMD processors OpenCV replaces some of its image functions with Intel's "IPP" versions.
// Those round a little differently, and the recogniser's thresholds were tuned with OpenCV's own
// arithmetic: with IPP, one stone of the upstream test photo img0811 is missed (measured on an
// x86_64 emulator; switching IPP off costs no noticeable time). On ARM phones there is no IPP and
// this does nothing.
void useReferenceArithmetic() {
  cv::ipp::setUseIPP(false);
  // One thread only, as the recogniser itself asks for at its entry (gr_run.cpp explains why:
  // OpenCV's own worker threads have a known race). The app's extra calls must do the same.
  cv::setNumThreads(0);
}

}  // namespace baduk
