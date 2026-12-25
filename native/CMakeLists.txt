cmake_minimum_required(VERSION 3.22)
project(enigma_whisper C CXX)

get_filename_component(WHISPER_REAL_DIR "${WHISPER_DIR}" REALPATH)
add_compile_options(
    "-ffile-prefix-map=${WHISPER_DIR}=whisper.cpp"
    "-ffile-prefix-map=${WHISPER_REAL_DIR}=whisper.cpp"
    "-ffile-prefix-map=${CMAKE_CURRENT_SOURCE_DIR}=native"
)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if(NOT WHISPER_DIR)
    message(FATAL_ERROR "Set WHISPER_DIR to a whisper.cpp v1.9.6 checkout")
endif()

set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)
set(CMAKE_POSITION_INDEPENDENT_CODE ON)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_CCACHE OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_SERVER OFF CACHE BOOL "" FORCE)

add_compile_options(-fvisibility=hidden -ffunction-sections -fdata-sections)
add_subdirectory(${WHISPER_DIR} whisper)

add_library(${JNI_LIBRARY_NAME} SHARED whisper_jni.cpp)
target_link_libraries(${JNI_LIBRARY_NAME} PRIVATE whisper log)
target_link_options(${JNI_LIBRARY_NAME} PRIVATE
    -Wl,--gc-sections -Wl,--exclude-libs,ALL -Wl,-z,max-page-size=16384 -s)
