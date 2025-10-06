cmake_minimum_required(VERSION 3.18.1)

# Set the project name
project("opencv-native")

# Create the library
add_library(
        opencv-native
        SHARED
        native-lib.cpp
)

# Find the log library
find_library(
        log-lib
        log
)

# Link libraries
target_link_libraries(
        opencv-native
        ${log-lib}
)