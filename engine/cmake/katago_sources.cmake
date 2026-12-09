# Builds KATAGO_SOURCES: the list of KataGo .cpp files to compile.
#
# The list is read from KataGo's own build file (the `add_executable(katago ...)` block), so upgrading
# KataGo to a newer version does not need a hand-maintained copy here. The only change made to the list
# is the neural-net backend, which is fixed to Eigen (the CPU backend).
set(_katago_dir ${CMAKE_CURRENT_SOURCE_DIR}/${KATAGO_CPP_DIR})

file(READ ${_katago_dir}/CMakeLists.txt _upstream)
string(REGEX MATCH "add_executable\\(katago[^)]*\\)" _block "${_upstream}")
string(REGEX MATCHALL "[a-z]+/[A-Za-z0-9_]+\\.cpp" _relative_sources "${_block}")
list(APPEND _relative_sources neuralnet/eigenbackend.cpp main.cpp)
list(REMOVE_DUPLICATES _relative_sources)

list(LENGTH _relative_sources _count)
if(_count LESS 100)
  message(FATAL_ERROR
    "Only ${_count} KataGo source files were found in ${_katago_dir}/CMakeLists.txt. "
    "Its layout has probably changed: list the source files by hand in engine/cmake/katago_sources.cmake.")
endif()

set(KATAGO_SOURCES "")
foreach(_source ${_relative_sources})
  if(NOT EXISTS ${_katago_dir}/${_source})
    message(FATAL_ERROR "KataGo source file not found: ${_katago_dir}/${_source}")
  endif()
  list(APPEND KATAGO_SOURCES ${KATAGO_CPP_DIR}/${_source})
endforeach()
message(STATUS "Baduk: ${_count} KataGo source files")
