cmake_minimum_required(VERSION 3.22.1)
project(thetext3_engine LANGUAGES CXX)

add_library(thetext3_engine SHARED native_engine.cpp)

target_compile_features(thetext3_engine PRIVATE cxx_std_17)
target_compile_options(thetext3_engine PRIVATE -Wall -Wextra -Wpedantic -O2)
