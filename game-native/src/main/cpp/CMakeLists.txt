cmake_minimum_required(VERSION 3.22.1)
project("langclient_native")

add_library(
    langclient_native
    SHARED
    langclient_jni.cpp
)

find_library(log-lib log)

target_link_libraries(
    langclient_native
    ${log-lib}
)
