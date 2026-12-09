# OpenCV, linked statically: only the functions the recogniser really calls end up in the app.
#
# Defines the target `baduk_opencv`. The files come from the "OpenCV Android SDK" package, unpacked to
# vision/third_party/OpenCV-android-sdk (see vision/README.md, "Where OpenCV comes from").
set(BADUK_OPENCV_NATIVE "${CMAKE_CURRENT_SOURCE_DIR}/third_party/OpenCV-android-sdk/sdk/native"
    CACHE PATH "The sdk/native folder of the OpenCV Android SDK")

if(NOT EXISTS "${BADUK_OPENCV_NATIVE}/jni/include/opencv2/core.hpp")
  message(FATAL_ERROR
    "OpenCV is missing: ${BADUK_OPENCV_NATIVE} has no jni/include/opencv2/core.hpp.\n"
    "Unpack the OpenCV Android SDK to vision/third_party - see vision/README.md, 'Where OpenCV comes from'.")
endif()

# The OpenCV modules the recogniser uses, each before the ones it depends on.
set(_modules imgproc geometry flann core)

# What those modules need themselves. The lists are the ones in sdk/native/jni/OpenCV-<abi>.mk,
# without the image-file and neural-network libraries (the recogniser reads no files and runs no network).
if(ANDROID_ABI STREQUAL "arm64-v8a")
  set(_helpers tegra_hal kleidicv_hal kleidicv_thread kleidicv tbb cpufeatures ittnotify)
elseif(ANDROID_ABI STREQUAL "x86_64")
  set(_helpers ipphal ippiw ippicv tbb cpufeatures ittnotify)
else()
  message(FATAL_ERROR "The board recogniser is set up for arm64-v8a and x86_64 only, not for '${ANDROID_ABI}'. "
                      "To add an ABI, list its helper libraries here (see sdk/native/jni/OpenCV-${ANDROID_ABI}.mk).")
endif()

set(_files)
foreach(_module ${_modules})
  list(APPEND _files "${BADUK_OPENCV_NATIVE}/staticlibs/${ANDROID_ABI}/libopencv_${_module}.a")
endforeach()
foreach(_helper ${_helpers})
  list(APPEND _files "${BADUK_OPENCV_NATIVE}/3rdparty/libs/${ANDROID_ABI}/lib${_helper}.a")
endforeach()
foreach(_file ${_files})
  if(NOT EXISTS "${_file}")
    message(FATAL_ERROR "OpenCV library not found: ${_file}")
  endif()
endforeach()

add_library(baduk_opencv INTERFACE)
target_include_directories(baduk_opencv SYSTEM INTERFACE "${BADUK_OPENCV_NATIVE}/jni/include")
# The group lets the linker go back and forth between the archives, whatever their order.
target_link_libraries(baduk_opencv INTERFACE -Wl,--start-group ${_files} -Wl,--end-group z dl m log)
