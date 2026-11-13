cmake_minimum_required(VERSION 3.22.1)
project("aiagent")

add_library(terminal-pty SHARED
    terminal_pty.c
)

find_library(log-lib log)

target_link_libraries(terminal-pty
    ${log-lib}
)
