// Settings of the OpenCV library that the recogniser relies on.
#pragma once

namespace baduk {

// Call on the thread that is about to run the recogniser or one of its parts, before every run
// (one of the settings is per thread).
void useReferenceArithmetic();

}  // namespace baduk
