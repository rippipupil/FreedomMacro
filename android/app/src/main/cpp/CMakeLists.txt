cmake_minimum_required(VERSION 3.18)
project(fminput C)
add_library(fminput SHARED uinput.c)
target_compile_options(fminput PRIVATE -Wall -Wextra -Werror)
