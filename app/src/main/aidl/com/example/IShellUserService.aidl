package com.example;

interface IShellUserService {
    void destroy() = 16777114;
    String execCommand(String cmd, int timeoutSec) = 1;
}
