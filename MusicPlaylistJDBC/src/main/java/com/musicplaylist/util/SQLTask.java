package com.musicplaylist.util;

@FunctionalInterface
public interface SQLTask {
    void run() throws Exception;
}
