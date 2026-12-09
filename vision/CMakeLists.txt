# Native build of the board recogniser.
#
#   gobanrecog        the recogniser's own sources (src/main/cpp/gobanrecog), see SOURCE.txt in that folder
#   baduk_vision_jni  libbaduk_vision_jni.so = gobanrecog + the bridge in src/main/cpp/jni + OpenCV. This is what the app loads.
#   gobanrecog_cli    a command-line program that reads a raw image file - for tests over adb, not packaged
#
# The pieces are in cmake/*.cmake so each file stays short.
cmake_minimum_required(VERSION 3.22.1)
project(baduk_vision LANGUAGES CXX)

# gnu++17 is the C++ dialect the recogniser is written in and built with upstream.
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS ON)

include(cmake/compile_jobs.cmake)
include(cmake/optimisation.cmake)
include(cmake/opencv.cmake)
include(cmake/gobanrecog.cmake)

add_library(baduk_vision_jni SHARED
  src/main/cpp/jni/flat_board_jni.cpp
  src/main/cpp/jni/opencv_setup.cpp
  src/main/cpp/jni/recognition_text.cpp
  src/main/cpp/jni/recognizer_jni.cpp
)
target_compile_options(baduk_vision_jni PRIVATE -Wall -Wextra -fexceptions -frtti -fvisibility=hidden)
target_link_libraries(baduk_vision_jni PRIVATE gobanrecog)
# Keep only what the JNI functions can reach, and do not re-export the recogniser's, OpenCV's or the C++ runtime's symbols.
target_link_options(baduk_vision_jni PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)

add_executable(gobanrecog_cli src/main/cpp/cli/main.cpp)
target_compile_options(gobanrecog_cli PRIVATE -w -fexceptions -frtti)
target_link_libraries(gobanrecog_cli PRIVATE gobanrecog)
target_link_options(gobanrecog_cli PRIVATE -Wl,--gc-sections)
