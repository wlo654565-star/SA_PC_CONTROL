cmake_minimum_required(VERSION 3.22.1)
project(SA_PC_CONTROL C)

add_library(SAControl SHARED
    sa_control.c
    jni_bridge.c
)

target_include_directories(SAControl PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_compile_features(SAControl PRIVATE c_std_11)
target_compile_options(SAControl PRIVATE -Wall -Wextra -Werror -fvisibility=hidden)
target_link_options(SAControl PRIVATE
    "-Wl,--no-undefined"
    "-Wl,-z,relro"
    "-Wl,-z,now"
)
set_target_properties(SAControl PROPERTIES OUTPUT_NAME "SAControl")
