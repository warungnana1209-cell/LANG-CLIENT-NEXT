cmake_minimum_required(VERSION 3.22.1)
project("langclient_bridge")

add_library(
    langclient_bridge
    SHARED
    langclient_jni.cpp
)

find_library(log-lib log)
target_link_libraries(langclient_bridge ${log-lib})
