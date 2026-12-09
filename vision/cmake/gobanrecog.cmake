# The recogniser itself: finds the board in a photo and reads the stones. Defines the target `gobanrecog`.
set(_dir src/main/cpp/gobanrecog)

add_library(gobanrecog STATIC
  ${_dir}/gr_constants.cpp
  ${_dir}/gr_detect.cpp
  ${_dir}/gr_detect_proposers.cpp
  ${_dir}/gr_grid.cpp
  ${_dir}/gr_parity.cpp
  ${_dir}/gr_run.cpp
  ${_dir}/gr_sgf.cpp
  ${_dir}/gr_stonelattice.cpp
  ${_dir}/gr_stones.cpp
  ${_dir}/gr_types.cpp
  ${_dir}/gr_testbridge.cpp   # only the command-line program uses it; the linker leaves it out of the app
)
# include/ holds the two headers other code may use; the rest of the folder is internal.
target_include_directories(gobanrecog PUBLIC ${_dir}/include PRIVATE ${_dir})
target_compile_options(gobanrecog PRIVATE
  -w                                    # third-party code: its warnings are not ours to fix
  -fexceptions -frtti
  -fvisibility=hidden -fvisibility-inlines-hidden
  -ffunction-sections -fdata-sections   # lets the linker drop what the app never calls
  # No fused multiply-add: the recogniser's thresholds were tuned with plain arithmetic, and the
  # upstream tests expect bit-identical results on every CPU.
  -ffp-contract=off
)
target_link_libraries(gobanrecog PUBLIC baduk_opencv)
