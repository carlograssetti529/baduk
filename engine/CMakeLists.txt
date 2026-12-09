# Native build of the on-device Go engine.
#
#   katago_core  KataGo's own sources, unmodified, with the CPU (Eigen) neural-net backend
#   katago_jni   libkatago_jni.so = katago_core + the bridge in src/main/cpp. This is what the app loads.
#   katago_cli   the plain `katago` command-line program - for speed tests and self-tests over adb, not packaged
#
# The pieces are in cmake/*.cmake so each file stays short.
cmake_minimum_required(VERSION 3.22.1)
project(baduk_engine LANGUAGES CXX)

# Relative on purpose: it keeps the object-file paths short, which matters on Windows.
set(KATAGO_CPP_DIR third_party/KataGo/cpp)
set(EIGEN_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/eigen)

if(NOT EXISTS ${CMAKE_CURRENT_SOURCE_DIR}/${KATAGO_CPP_DIR}/main.cpp OR NOT EXISTS ${EIGEN_DIR}/Eigen/Core)
  message(FATAL_ERROR "KataGo or Eigen sources are missing in engine/third_party. See README, section 'First build'.")
endif()

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

include(cmake/compile_jobs.cmake)
include(cmake/katago_sources.cmake)
include(cmake/katago_flags.cmake)

add_library(katago_core OBJECT ${KATAGO_SOURCES})
baduk_apply_katago_flags(katago_core)

add_library(katago_jni SHARED
  src/main/cpp/line_queue.cpp
  src/main/cpp/stream_bufs.cpp
  src/main/cpp/engine_host.cpp
  src/main/cpp/katago_jni.cpp
)
target_compile_options(katago_jni PRIVATE -Wall -Wextra -fexceptions -frtti -fvisibility=hidden)
target_link_libraries(katago_jni PRIVATE katago_core z log)
# Keep only what the JNI functions can reach, and do not re-export KataGo's or the C++ runtime's symbols.
target_link_options(katago_jni PRIVATE -Wl,--gc-sections -Wl,--exclude-libs,ALL)

add_executable(katago_cli $<TARGET_OBJECTS:katago_core>)
set_target_properties(katago_cli PROPERTIES LINKER_LANGUAGE CXX OUTPUT_NAME katago)
target_link_libraries(katago_cli PRIVATE z)
target_link_options(katago_cli PRIVATE -Wl,--gc-sections)
