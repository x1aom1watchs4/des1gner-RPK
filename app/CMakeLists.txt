cmake_minimum_required(VERSION 3.22.1)
project(rpkbuilder_node LANGUAGES CXX)

add_library(rpkbuilder_node SHARED src/main/cpp/node-runtime.cpp)
target_include_directories(rpkbuilder_node PRIVATE node-mobile/include/node)
add_library(node SHARED IMPORTED)
set_target_properties(node PROPERTIES IMPORTED_LOCATION "${CMAKE_CURRENT_SOURCE_DIR}/node-mobile/bin/${ANDROID_ABI}/libnode.so")
find_library(log-lib log)
target_link_libraries(rpkbuilder_node node ${log-lib})
