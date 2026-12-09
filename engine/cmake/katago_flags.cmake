# Compiler settings for the KataGo sources.

# Always optimise, whatever build type Gradle asks for. KataGo without optimisation is about ten times slower.
foreach(_config DEBUG RELEASE RELWITHDEBINFO MINSIZEREL)
  set(CMAKE_CXX_FLAGS_${_config} "-O3 -DNDEBUG")
endforeach()

function(baduk_apply_katago_flags target)
  set(_katago ${CMAKE_CURRENT_SOURCE_DIR}/${KATAGO_CPP_DIR})

  target_compile_definitions(${target} PUBLIC
    USE_EIGEN_BACKEND   # CPU neural-net backend: works on every phone, needs no GPU driver
    EIGEN_MPL2_ONLY     # refuse the parts of Eigen that are under the LGPL
    NO_GIT_REVISION     # do not look up a git revision at build time
    NO_LIBZIP           # libzip is only needed to write self-play training data
    # KataGo wants these three on platforms whose headers do not define them. Every Android ABI is little-endian.
    BYTE_ORDER=1234
    LITTLE_ENDIAN=1234
    BIG_ENDIAN=4321
  )

  target_include_directories(${target} PUBLIC ${_katago})
  target_include_directories(${target} SYSTEM PUBLIC
    ${_katago}/external
    ${_katago}/external/tclap-1.2.5/include
    ${_katago}/external/filesystem-1.5.8/include
    ${EIGEN_DIR}
  )

  target_compile_options(${target} PRIVATE
    -w                          # third-party code: its warnings are not ours to fix
    -fexceptions -frtti
    -fvisibility=hidden -fvisibility-inlines-hidden
    -ffunction-sections -fdata-sections   # lets the linker drop the parts of KataGo the app never calls
  )

  # KataGo assumes `char` is signed. On ARM it is unsigned unless told otherwise.
  if(ANDROID_ABI MATCHES "^arm")
    target_compile_options(${target} PRIVATE -fsigned-char)
  endif()
endfunction()
