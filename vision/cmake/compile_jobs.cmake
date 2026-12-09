# Optional limit on how many source files are compiled at the same time (the same switch as in engine/cmake).
#
# The recogniser's larger files need several hundred MB of memory per compiler process. On a computer with
# little free memory, set the environment variable BADUK_COMPILE_JOBS (for example to 2 or 3) before the first build:
#
#     set BADUK_COMPILE_JOBS=3        (Windows cmd)
#     $env:BADUK_COMPILE_JOBS = 3     (PowerShell)
#     export BADUK_COMPILE_JOBS=3     (macOS / Linux)
#
# It is read once, when CMake configures the build. Without it, Ninja uses every CPU core.
if(DEFINED ENV{BADUK_COMPILE_JOBS} AND NOT "$ENV{BADUK_COMPILE_JOBS}" STREQUAL "")
  set_property(GLOBAL PROPERTY JOB_POOLS baduk_compile=$ENV{BADUK_COMPILE_JOBS})
  set(CMAKE_JOB_POOL_COMPILE baduk_compile)
  message(STATUS "Baduk: compiling at most $ENV{BADUK_COMPILE_JOBS} files at a time")
endif()
