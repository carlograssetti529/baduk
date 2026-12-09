# Always optimise, whatever build type Gradle asks for. The recogniser is image arithmetic from start to
# finish; without optimisation a photo takes many times longer to read.
foreach(_config DEBUG RELEASE RELWITHDEBINFO MINSIZEREL)
  set(CMAKE_CXX_FLAGS_${_config} "-O3 -DNDEBUG")
endforeach()
